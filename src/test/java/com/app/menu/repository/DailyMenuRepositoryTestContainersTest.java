package com.app.menu.repository;

import com.app.menu.entity.DailyMeal;
import com.app.menu.entity.DailyMenu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test d'intégration avec TestContainers : démarre un conteneur PostgreSQL réel
 * et vérifie que DailyMenuRepository fonctionne contre une base PostgreSQL (CDC 4.1 - TestContainers obligatoire).
 *
 * Nécessite Docker local. Skippé dans le CI si la propriété système testcontainers.enabled n'est pas "true".
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "testcontainers.enabled", matches = "true")
@Testcontainers
class DailyMenuRepositoryTestContainersTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("regimenu")
            .withUsername("regimenu")
            .withPassword("regimenu_dev");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.sql.init.mode", () -> "always");
        registry.add("spring.sql.init.schema-locations", () -> "classpath:schema.sql");
    }

    @Autowired
    private DailyMenuRepository dailyMenuRepository;

    @Test
    void shouldPersistAndRetrieveMenuAgainstRealPostgreSQL() {
        // GIVEN
        LocalDate today = LocalDate.now();
        Long userId = 42L;
        DailyMenu menu = new DailyMenu(userId, today);
        menu.setMeals(List.of(
                new DailyMeal(101L, "Salade composée", "https://img.com/101.jpg", 15, true, true),
                new DailyMeal(102L, "Poulet rôti", "https://img.com/102.jpg", 35, false, false)
        ));

        // WHEN
        DailyMenu saved = dailyMenuRepository.save(menu);

        // THEN
        assertThat(saved.getId()).isNotNull();

        Optional<DailyMenu> reloaded = dailyMenuRepository
                .findTopByMenuDateAndUserProfileIdOrderByGeneratedAtDesc(today, userId);

        assertThat(reloaded).isPresent();
        assertThat(reloaded.get().getUserProfileId()).isEqualTo(userId);
        assertThat(reloaded.get().getMeals()).hasSize(2);
        assertThat(reloaded.get().getMeals().get(0).getTitle()).isEqualTo("Salade composée");
    }
}
