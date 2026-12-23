package com.app.admin.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.app.admin.dto.AdminUserDto;
import com.app.admin.dto.SpoonacularUsageDto;
import com.app.clientapi.usage.SpoonacularUsageService;
import com.app.profile.entity.AccountStatus;
import com.app.profile.entity.UserProfile;
import com.app.profile.entity.UserRole;
import com.app.profile.repository.UserProfileRepository;

/**
 * Opérations de supervision des comptes.
 */
@Service
@Transactional
public class AdminService {

    private final UserProfileRepository profileRepository;
    private final SpoonacularUsageService usageService;

    public AdminService(UserProfileRepository profileRepository, SpoonacularUsageService usageService) {
        this.profileRepository = profileRepository;
        this.usageService = usageService;
    }

    @Transactional(readOnly = true)
    public List<AdminUserDto> listUsers() {
        Map<Long, Integer> callsToday = usageService.countTodayByUser();
        return profileRepository.findAll().stream()
                .map(user -> toDto(user, callsToday))
                .toList();
    }

    /**
     * Consommation Spoonacular globale : jour en cours (UTC) et cumul.
     * Le cumul additionne les compteurs des comptes et les appels sans compte associé.
     */
    @Transactional(readOnly = true)
    public SpoonacularUsageDto getSpoonacularUsage() {
        int today = usageService.countToday();
        int todayByAccounts = usageService.countTodayByUser().values().stream()
                .mapToInt(Integer::intValue)
                .sum();
        int totalByAccounts = profileRepository.findAll().stream()
                .mapToInt(UserProfile::getRequestCount)
                .sum();

        return new SpoonacularUsageDto(
                usageService.today(),
                "UTC",
                today,
                today - todayByAccounts,
                totalByAccounts + usageService.countWithoutUser()
        );
    }

    public AdminUserDto suspendUser(Long id, Long adminId) {
        UserProfile user = getUser(id);
        ensureNotSelf(id, adminId);
        profileRepository.updateStatus(id, AccountStatus.SUSPENDED);
        user.setStatus(AccountStatus.SUSPENDED);
        return toDto(user, usageService.countTodayByUser());
    }

    public void deleteUser(Long id, Long adminId) {
        UserProfile user = getUser(id);
        ensureNotSelf(id, adminId);
        if (user.getRole() == UserRole.ROLE_ADMIN) {
            throw new IllegalStateException("Un compte administrateur ne peut pas être supprimé.");
        }
        profileRepository.deleteById(id);
    }

    private UserProfile getUser(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable pour l'id : " + id));
    }

    private void ensureNotSelf(Long id, Long adminId) {
        if (id.equals(adminId)) {
            throw new IllegalStateException("Un administrateur ne peut pas modifier son propre compte.");
        }
    }

    private AdminUserDto toDto(UserProfile user, Map<Long, Integer> callsToday) {
        return new AdminUserDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name(),
                user.getStatus().name(),
                user.getRequestCount(),
                callsToday.getOrDefault(user.getId(), 0),
                user.getCreatedAt()
        );
    }
}