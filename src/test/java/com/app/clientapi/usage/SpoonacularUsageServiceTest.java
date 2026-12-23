package com.app.clientapi.usage;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.app.profile.entity.UserProfile;
import com.app.profile.repository.UserProfileRepository;
import com.app.profile.service.ProfileService;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pas de @Transactional ici : recordCall ouvre sa propre transaction et ne verrait pas
 * un utilisateur créé dans une transaction de test non validée. Le nettoyage est donc manuel.
 */
@SpringBootTest
@ActiveProfiles("test")
class SpoonacularUsageServiceTest {

    @Autowired
    private SpoonacularUsageService usageService;
    @Autowired
    private SpoonacularUsageRepository usageRepository;
    @Autowired
    private UserProfileRepository profileRepository;
    @Autowired
    private ProfileService profileService;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private JdbcClient jdbcClient;

    private Long userId;

    @BeforeEach
    void createUser() {
        jdbcClient.sql("DELETE FROM spoonacular_calls").update();
        userId = profileRepository.save(new UserProfile("usage-user", "usage-user@regimenu.com")).getId();
    }

    @AfterEach
    void cleanUp() {
        profileRepository.deleteById(userId);
        jdbcClient.sql("DELETE FROM spoonacular_calls").update();
    }

    @Test
    void shouldCountCallsGloballyAndPerUser() {
        usageService.recordCall(userId);
        usageService.recordCall(userId);
        usageService.recordCall(null);

        assertThat(usageService.countToday()).isEqualTo(3);
        assertThat(usageService.countTodayByUser()).containsOnly(Map.entry(userId, 2));
        assertThat(usageService.countWithoutUser()).isEqualTo(1);
    }

    @Test
    void shouldRestartDailyCountButKeepRunningTotalOnNextDay() {
        profileRepository.incrementRequestCount(userId, 40); // cumul antérieur à l'US 17

        serviceAt("2026-03-10T12:00:00Z").recordCall(userId);
        SpoonacularUsageService nextDay = serviceAt("2026-03-11T00:00:00Z");
        assertThat(nextDay.countToday()).isZero();
        nextDay.recordCall(userId);

        assertThat(nextDay.countToday()).isEqualTo(1);
        assertThat(profileRepository.findById(userId).orElseThrow().getRequestCount()).isEqualTo(42);
    }

    @Test
    void shouldChangeDayAtMidnightUtcWhateverTheServerTimeZone() {
        // 23:59 UTC = 00:59 le lendemain à Paris : l'appel appartient encore au 10 mars
        assertThat(serviceAt("2026-03-10T23:59:59Z").today()).isEqualTo(LocalDate.of(2026, 3, 10));
        assertThat(serviceAt("2026-03-11T00:00:00Z").today()).isEqualTo(LocalDate.of(2026, 3, 11));
    }

    @Test
    void shouldKeepCallsWhenTheSurroundingOperationFails() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            usageService.recordCall(userId);
            status.setRollbackOnly();
        });

        assertThat(usageService.countToday()).isEqualTo(1);
        assertThat(profileRepository.findById(userId).orElseThrow().getRequestCount()).isEqualTo(1);
    }

    @Test
    void shouldKeepDailyTotalWhenAnAccountIsDeleted() {
        usageService.recordCall(userId);

        profileRepository.deleteById(userId);

        assertThat(usageService.countToday()).isEqualTo(1);
        assertThat(usageService.countTodayByUser()).isEmpty();
        assertThat(usageService.countWithoutUser()).isEqualTo(1);
    }

    private SpoonacularUsageService serviceAt(String instant) {
        Clock clock = Clock.fixed(Instant.parse(instant), ZoneId.of("Europe/Paris"));
        return new SpoonacularUsageService(usageRepository, profileService, clock);
    }
}