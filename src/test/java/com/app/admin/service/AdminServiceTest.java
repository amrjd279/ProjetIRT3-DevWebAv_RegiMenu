package com.app.admin.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.app.admin.dto.AdminUserDto;
import com.app.admin.dto.SpoonacularUsageDto;
import com.app.clientapi.usage.SpoonacularUsageService;
import com.app.profile.entity.AccountStatus;
import com.app.profile.entity.UserProfile;
import com.app.profile.entity.UserRole;
import com.app.profile.repository.UserProfileRepository;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserProfileRepository profileRepository;

    @Mock
    private SpoonacularUsageService usageService;

    @InjectMocks
    private AdminService adminService;

    @Test
    void shouldListUsersWithDailyCallCounts() {
        UserProfile user = user(42L, "alice", "alice@example.com", UserRole.ROLE_USER, 12);
        when(usageService.countTodayByUser()).thenReturn(Map.of(42L, 3));
        when(profileRepository.findAll()).thenReturn(List.of(user));

        List<AdminUserDto> users = adminService.listUsers();

        assertThat(users).hasSize(1);
        assertThat(users.get(0).id()).isEqualTo(42L);
        assertThat(users.get(0).username()).isEqualTo("alice");
        assertThat(users.get(0).role()).isEqualTo("ROLE_USER");
        assertThat(users.get(0).status()).isEqualTo("ACTIVE");
        assertThat(users.get(0).requestCount()).isEqualTo(12);
        assertThat(users.get(0).requestCountToday()).isEqualTo(3);
    }

    @Test
    void shouldReturnGlobalSpoonacularUsage() {
        LocalDate today = LocalDate.of(2026, 3, 10);
        UserProfile first = user(42L, "alice", "alice@example.com", UserRole.ROLE_USER, 12);
        UserProfile second = user(43L, "bob", "bob@example.com", UserRole.ROLE_ADMIN, 13);
        when(usageService.countToday()).thenReturn(10);
        when(usageService.countTodayByUser()).thenReturn(Map.of(42L, 4, 43L, 3));
        when(profileRepository.findAll()).thenReturn(List.of(first, second));
        when(usageService.today()).thenReturn(today);
        when(usageService.countWithoutUser()).thenReturn(3);

        SpoonacularUsageDto usage = adminService.getSpoonacularUsage();

        assertThat(usage.date()).isEqualTo(today);
        assertThat(usage.timeZone()).isEqualTo("UTC");
        assertThat(usage.requestCountToday()).isEqualTo(10);
        assertThat(usage.withoutAccountToday()).isEqualTo(3);
        assertThat(usage.requestCountTotal()).isEqualTo(28);
    }

    @Test
    void shouldSuspendAnotherUser() {
        UserProfile user = user(42L, "alice", "alice@example.com", UserRole.ROLE_USER, 12);
        when(profileRepository.findById(42L)).thenReturn(Optional.of(user));
        when(usageService.countTodayByUser()).thenReturn(Map.of(42L, 2));

        AdminUserDto suspended = adminService.suspendUser(42L, 99L);

        verify(profileRepository).updateStatus(42L, AccountStatus.SUSPENDED);
        assertThat(user.getStatus()).isEqualTo(AccountStatus.SUSPENDED);
        assertThat(suspended.status()).isEqualTo("SUSPENDED");
        assertThat(suspended.requestCountToday()).isEqualTo(2);
    }

    @Test
    void shouldRejectSelfSuspension() {
        UserProfile user = user(42L, "alice", "alice@example.com", UserRole.ROLE_ADMIN, 12);
        when(profileRepository.findById(42L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> adminService.suspendUser(42L, 42L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("propre compte");

        verify(profileRepository, never()).updateStatus(42L, AccountStatus.SUSPENDED);
    }

    @Test
    void shouldDeleteAnotherUserAccount() {
        UserProfile user = user(42L, "alice", "alice@example.com", UserRole.ROLE_USER, 12);
        when(profileRepository.findById(42L)).thenReturn(Optional.of(user));

        adminService.deleteUser(42L, 99L);

        verify(profileRepository).deleteById(42L);
        verify(profileRepository, never()).updateStatus(42L, AccountStatus.SUSPENDED);
    }

    @Test
    void shouldRejectSelfDeletion() {
        UserProfile user = user(42L, "alice", "alice@example.com", UserRole.ROLE_ADMIN, 12);
        when(profileRepository.findById(42L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> adminService.deleteUser(42L, 42L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("propre compte");

        verify(profileRepository, never()).deleteById(42L);
    }

    @Test
    void shouldRejectDeletionOfAdministratorAccount() {
        UserProfile admin = user(42L, "root", "root@example.com", UserRole.ROLE_ADMIN, 12);
        when(profileRepository.findById(42L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> adminService.deleteUser(42L, 99L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("administrateur");

        verify(profileRepository, never()).deleteById(42L);
    }

    @Test
    void shouldRejectUnknownUser() {
        when(profileRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminService.deleteUser(404L, 99L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("404");

        verify(profileRepository, never()).deleteById(404L);
        verifyNoMoreInteractions(profileRepository);
    }

    private UserProfile user(Long id, String username, String email, UserRole role, int requestCount) {
        UserProfile user = new UserProfile(username, email);
        user.setId(id);
        user.setRole(role);
        user.setStatus(AccountStatus.ACTIVE);
        user.setRequestCount(requestCount);
        user.setCreatedAt(LocalDateTime.of(2026, 3, 10, 12, 0));
        return user;
    }
}
