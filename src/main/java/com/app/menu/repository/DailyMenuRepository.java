package com.app.menu.repository;

import com.app.menu.entity.DailyMeal;
import com.app.menu.model.MealType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.app.menu.entity.DailyMenu;

/**
 * Contrat de persistance pour les menus quotidiens.
 * Les implémentations doivent utiliser Spring JdbcClient (pas de JPA).
 */
public interface DailyMenuRepository {
 // Trouve le menu le plus récent pour un utilisateur donné à une date spécifique.
    Optional<DailyMenu> findTopByMenuDateAndUserProfileIdOrderByGeneratedAtDesc(LocalDate menuDate, Long userProfileId);
 //Trouve le menu le plus récent pour un utilisateur donné à une date spécifique mais pour un utilisateur anonyme (userProfileId = null).
    Optional<DailyMenu> findTopByMenuDateAndUserProfileIdIsNullOrderByGeneratedAtDesc(LocalDate menuDate);

    // US 14 : menus validés de l'utilisateur, strictement avant la date donnée, du plus récent au plus ancien (avec leurs plats).
    List<DailyMenu> findValidatedByUserProfileIdBefore(Long userProfileId, LocalDate beforeDate);

    DailyMenu save(DailyMenu dailyMenu);

    void updateValidationStatus(Long menuId, boolean isValidated, java.time.LocalDateTime validatedAt);
    void replaceMealByType(Long dailyMenuId, MealType mealType, DailyMeal newMeal);
}
