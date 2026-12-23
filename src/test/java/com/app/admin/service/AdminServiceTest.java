package com.app.admin.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.app.admin.dto.AdminUserDto;
import com.app.admin.dto.SpoonacularUsageDto;
import com.app.clientapi.usage.SpoonacularUsageService;
import com.app.profile.entity.UserProfile;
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
    void shouldListDailyAndTotalCountsForEachUser() {
        when(profileRepository.findAll()).thenReturn(List.of(user(1L, 100), user(2L, 20)));
        when(usageService.countTodayByUser()).thenReturn(Map.of(1L, 4));

        assertThat(adminService.listUsers())
                .extracting(AdminUserDto::id, AdminUserDto::requestCountToday, AdminUserDto::requestCount)
                .containsExactly(tuple(1L, 4, 100), tuple(2L, 0, 20));
    }

    @Test
    void shouldAddCallsWithoutAccountToGlobalUsage() {
        LocalDate today = LocalDate.of(2026, 12, 23);
        when(profileRepository.findAll()).thenReturn(List.of(user(1L, 100), user(2L, 20)));
        when(usageService.today()).thenReturn(today);
        when(usageService.countToday()).thenReturn(7);
        when(usageService.countTodayByUser()).thenReturn(Map.of(1L, 4));
        when(usageService.countWithoutUser()).thenReturn(8);

        assertThat(adminService.getSpoonacularUsage())
                .isEqualTo(new SpoonacularUsageDto(today, "UTC", 7, 3, 128));
    }

    private UserProfile user(Long id, int requestCount) {
        UserProfile user = new UserProfile("user" + id, "user" + id + "@regimenu.com");
        user.setId(id);
        user.setRequestCount(requestCount);
        return user;
    }
}