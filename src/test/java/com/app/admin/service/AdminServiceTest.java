package com.app.admin.service;

import com.app.admin.dto.AdminUserDto;
import com.app.admin.dto.SpoonacularUsageDto;
import com.app.clientapi.usage.SpoonacularUsageService;
import com.app.profile.entity.AccountStatus;
import com.app.profile.entity.UserProfile;
import com.app.profile.entity.UserRole;
import com.app.profile.repository.UserProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires du module Admin avec Mockito (CDC 4.6 / US 18).
 * Isole AdminService de UserProfileRepository et SpoonacularUsageService.
 */
@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserProfileRepository profileRepository;

    @Mock
    private SpoonacularUsageService usageService;

    @InjectMocks
    private AdminService adminService;

    @Test
    void shouldListUsersWithDtoMapping() {
        // GIVEN
        UserProfile user = new UserProfile("alice", "alice@regimenu.com");
        user.setId(1L);
        user.setRole(UserRole.ROLE_USER);
        user.setStatus(AccountStatus.ACTIVE);
        user.setRequestCount(5);
        user.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));

        when(profileRepository.findAll()).thenReturn(List.of(user));
        when(usageService.countTodayByUser()).thenReturn(Map.of(1L, 3));

        // WHEN
        List<AdminUserDto> result = adminService.listUsers();

        // THEN
        assertThat(result).hasSize(1);
        AdminUserDto dto = result.get(0);
        assertThat(dto.username()).isEqualTo("alice");
        assertThat(dto.role()).isEqualTo("ROLE_USER");
        assertThat(dto.status()).isEqualTo("ACTIVE");
        assertThat(dto.requestCount()).isEqualTo(5);
        assertThat(dto.requestCountToday()).isEqualTo(3);
        verify(profileRepository).findAll();
    }

    @Test
    void shouldSuspendUser() {
        // GIVEN
        Long userId = 2L;
        Long adminId = 1L;
        UserProfile user = new UserProfile("bob", "bob@regimenu.com");
        user.setId(userId);
        user.setRole(UserRole.ROLE_USER);
        user.setStatus(AccountStatus.ACTIVE);

        when(profileRepository.findById(userId)).thenReturn(Optional.of(user));
        when(usageService.countTodayByUser()).thenReturn(Map.of());

        // WHEN
        AdminUserDto result = adminService.suspendUser(userId, adminId);

        // THEN
        assertThat(result.status()).isEqualTo("SUSPENDED");
        verify(profileRepository).updateStatus(userId, AccountStatus.SUSPENDED);
    }

    @Test
    void shouldRejectSelfSuspension() {
        // GIVEN
        Long sameId = 5L;
        when(profileRepository.findById(sameId)).thenReturn(
                Optional.of(new UserProfile("me", "me@regimenu.com")));

        // WHEN + THEN
        assertThatThrownBy(() -> adminService.suspendUser(sameId, sameId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Un administrateur ne peut pas modifier son propre compte.");
    }

    @Test
    void shouldRejectAdminDeletion() {
        // GIVEN
        Long adminId = 3L;
        UserProfile admin = new UserProfile("admin", "admin@regimenu.com");
        admin.setId(adminId);
        admin.setRole(UserRole.ROLE_ADMIN);

        when(profileRepository.findById(adminId)).thenReturn(Optional.of(admin));

        // WHEN + THEN
        assertThatThrownBy(() -> adminService.deleteUser(adminId, adminId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Un compte administrateur ne peut pas être supprimé.");
    }

    @Test
    void shouldDeleteNonAdminUser() {
        // GIVEN
        Long userId = 4L;
        Long adminId = 1L;
        UserProfile user = new UserProfile("guest", "guest@regimenu.com");
        user.setId(userId);
        user.setRole(UserRole.ROLE_USER);

        when(profileRepository.findById(userId)).thenReturn(Optional.of(user));

        // WHEN
        adminService.deleteUser(userId, adminId);

        // THEN
        verify(profileRepository).deleteById(userId);
    }

    @Test
    void shouldGetSpoonacularUsage() {
        // GIVEN
        when(usageService.countToday()).thenReturn(100);
        when(usageService.countTodayByUser()).thenReturn(Map.of(1L, 60, 2L, 20));
        when(usageService.countWithoutUser()).thenReturn(10);
        when(profileRepository.findAll()).thenReturn(List.of(
                userWithRequestCount(1L, 30),
                userWithRequestCount(2L, 15)
        ));
        when(usageService.today()).thenReturn(java.time.LocalDate.of(2026, 12, 23));

        // WHEN
        SpoonacularUsageDto result = adminService.getSpoonacularUsage();

        // THEN
        assertThat(result.requestCountToday()).isEqualTo(100);
        assertThat(result.withoutAccountToday()).isEqualTo(20); // 100 - (60+20)
        assertThat(result.requestCountTotal()).isEqualTo(55); // 30+15+10
        assertThat(result.timeZone()).isEqualTo("UTC");
    }

    private UserProfile userWithRequestCount(Long id, int count) {
        UserProfile u = new UserProfile("u" + id, "u" + id + "@regimenu.com");
        u.setId(id);
        u.setRequestCount(count);
        return u;
    }
}
