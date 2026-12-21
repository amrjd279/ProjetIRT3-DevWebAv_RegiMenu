package com.app.menu.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.app.menu.model.MealType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.app.menu.entity.DailyMeal;
import com.app.menu.entity.DailyMenu;

/**
 * Implémentation du repository Menu utilisant Spring JdbcClient (exigé par le cahier des charges).
 * Toutes les requêtes SQL sont écrites explicitement et paramétrées.
 */
@Repository
public class DailyMenuJdbcRepository implements DailyMenuRepository {

    private final JdbcClient jdbcClient;

    public DailyMenuJdbcRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Optional<DailyMenu> findTopByMenuDateAndUserProfileIdOrderByGeneratedAtDesc(LocalDate menuDate, Long userProfileId) {
        String sql = """
            SELECT id, user_profile_id, menu_date, generated_at, is_validated, validated_at
            FROM daily_menus
            WHERE menu_date = :menuDate AND user_profile_id = :userProfileId
            ORDER BY generated_at DESC
            LIMIT 1
            """;

        Optional<DailyMenu> menuOpt = jdbcClient.sql(sql)
                .param("menuDate", menuDate)
                .param("userProfileId", userProfileId)
                .query((rs, rowNum) -> new DailyMenu(
                        rs.getLong("id"),
                        rs.getObject("user_profile_id", Long.class),
                        rs.getDate("menu_date").toLocalDate(),
                        rs.getTimestamp("generated_at").toLocalDateTime(),
                        rs.getBoolean("is_validated"),
                        rs.getTimestamp("validated_at") != null ? rs.getTimestamp("validated_at").toLocalDateTime() : null,
                        null
                ))
                .optional();

        menuOpt.ifPresent(this::loadMealsForMenu);
        return menuOpt;
    }

    @Override
    public Optional<DailyMenu> findTopByMenuDateAndUserProfileIdIsNullOrderByGeneratedAtDesc(LocalDate menuDate) {
        String sql = """
            SELECT id, user_profile_id, menu_date, generated_at, is_validated, validated_at
            FROM daily_menus
            WHERE menu_date = :menuDate AND user_profile_id IS NULL
            ORDER BY generated_at DESC
            LIMIT 1
            """;

        Optional<DailyMenu> menuOpt = jdbcClient.sql(sql)
                .param("menuDate", menuDate)
                .query((rs, rowNum) -> new DailyMenu(
                        rs.getLong("id"),
                        null,
                        rs.getDate("menu_date").toLocalDate(),
                        rs.getTimestamp("generated_at").toLocalDateTime(),
                        rs.getBoolean("is_validated"),
                        rs.getTimestamp("validated_at") != null ? rs.getTimestamp("validated_at").toLocalDateTime() : null,
                        null
                ))
                .optional();

        menuOpt.ifPresent(this::loadMealsForMenu);
        return menuOpt;
    }

    /**
     * US 14 : historique des menus validés des jours précédents pour un utilisateur.
     * Tri chronologique décroissant (le plus récent en premier).
     */
    @Override
    public List<DailyMenu> findValidatedByUserProfileIdBefore(Long userProfileId, LocalDate beforeDate) {
        String sql = """
            SELECT id, user_profile_id, menu_date, generated_at, is_validated, validated_at
            FROM daily_menus
            WHERE user_profile_id = :userProfileId
              AND is_validated = TRUE
              AND menu_date < :beforeDate
            ORDER BY menu_date DESC, validated_at DESC
            """;

        List<DailyMenu> menus = jdbcClient.sql(sql)
                .param("userProfileId", userProfileId)
                .param("beforeDate", beforeDate)
                .query((rs, rowNum) -> new DailyMenu(
                        rs.getLong("id"),
                        rs.getObject("user_profile_id", Long.class),
                        rs.getDate("menu_date").toLocalDate(),
                        rs.getTimestamp("generated_at").toLocalDateTime(),
                        rs.getBoolean("is_validated"),
                        rs.getTimestamp("validated_at") != null ? rs.getTimestamp("validated_at").toLocalDateTime() : null,
                        null
                ))
                .list();

        menus.forEach(this::loadMealsForMenu);
        return menus;
    }

    @Override
    @Transactional
    public DailyMenu save(DailyMenu dailyMenu) {
        KeyHolder keyHolder = new GeneratedKeyHolder();

        String insertMenuSql = """
            INSERT INTO daily_menus (user_profile_id, menu_date, generated_at, is_validated, validated_at)
            VALUES (:userProfileId, :menuDate, :generatedAt, :isValidated, :validatedAt)
            """;

        LocalDateTime generatedAt = dailyMenu.getGeneratedAt() != null ? dailyMenu.getGeneratedAt() : LocalDateTime.now();
        dailyMenu.setGeneratedAt(generatedAt);

        jdbcClient.sql(insertMenuSql)
                .param("userProfileId", dailyMenu.getUserProfileId())
                .param("menuDate", dailyMenu.getMenuDate())
                .param("generatedAt", generatedAt)
                .param("isValidated", dailyMenu.isValidated())
                .param("validatedAt", dailyMenu.getValidatedAt())
                .update(keyHolder, "id");

        Number key = keyHolder.getKey();
        if (key != null) {
            dailyMenu.setId(key.longValue());
        }

        if (dailyMenu.getMeals() != null && !dailyMenu.getMeals().isEmpty()) {
            String insertMealSql = """
                INSERT INTO daily_meals (daily_menu_id, external_recipe_id, title, image_url, ready_in_minutes, is_vegetarian, is_vegan, meal_type)
                VALUES (:dailyMenuId, :externalRecipeId, :title, :imageUrl, :readyInMinutes, :isVegetarian, :isVegan, :mealType)
                """;

            for (DailyMeal meal : dailyMenu.getMeals()) {
                KeyHolder mealKeyHolder = new GeneratedKeyHolder();
                meal.setDailyMenuId(dailyMenu.getId());

                jdbcClient.sql(insertMealSql)
                        .param("dailyMenuId", dailyMenu.getId())
                        .param("externalRecipeId", meal.getExternalRecipeId())
                        .param("title", meal.getTitle())
                        .param("imageUrl", meal.getImageUrl())
                        .param("readyInMinutes", meal.getReadyInMinutes())
                        .param("isVegetarian", meal.getIsVegetarian() != null ? meal.getIsVegetarian() : false)
                        .param("isVegan", meal.getIsVegan() != null ? meal.getIsVegan() : false)
                        .param("mealType", meal.getMealType() != null ? meal.getMealType().name() : MealType.LUNCH.name())
                        .update(mealKeyHolder, "id");

                Number mealKey = mealKeyHolder.getKey();
                if (mealKey != null) {
                    meal.setId(mealKey.longValue());
                }
            }
        }

        return dailyMenu;
    }

    private void loadMealsForMenu(DailyMenu menu) {
        String sql = """
            SELECT id, daily_menu_id, external_recipe_id, title, image_url, ready_in_minutes, is_vegetarian, is_vegan, meal_type
            FROM daily_meals
            WHERE daily_menu_id = :dailyMenuId
            ORDER BY id ASC
            """;

        List<DailyMeal> meals = jdbcClient.sql(sql)
                .param("dailyMenuId", menu.getId())
                .query((rs, rowNum) -> {
                    String rawType = rs.getString("meal_type");
                    MealType mealType = (rawType != null) ? MealType.valueOf(rawType) : MealType.LUNCH;
                    return new DailyMeal(
                            rs.getLong("id"),
                            rs.getLong("daily_menu_id"),
                            rs.getLong("external_recipe_id"),
                            rs.getString("title"),
                            rs.getString("image_url"),
                            rs.getInt("ready_in_minutes"),
                            rs.getBoolean("is_vegetarian"),
                            rs.getBoolean("is_vegan"),
                            mealType
                    );
                })
                .list();

        menu.setMeals(meals);
    }

    @Override
    @Transactional
    public void replaceMealByType(Long dailyMenuId, MealType mealType, DailyMeal newMeal) {
        String sql = """
            UPDATE daily_meals
            SET external_recipe_id = :externalRecipeId,
                title = :title,
                image_url = :imageUrl,
                ready_in_minutes = :readyInMinutes,
                is_vegetarian = :isVegetarian,
                is_vegan = :isVegan
            WHERE daily_menu_id = :dailyMenuId AND meal_type = :mealType
            """;

        jdbcClient.sql(sql)
                .param("externalRecipeId", newMeal.getExternalRecipeId())
                .param("title", newMeal.getTitle())
                .param("imageUrl", newMeal.getImageUrl())
                .param("readyInMinutes", newMeal.getReadyInMinutes())
                .param("isVegetarian", newMeal.getIsVegetarian() != null ? newMeal.getIsVegetarian() : false)
                .param("isVegan", newMeal.getIsVegan() != null ? newMeal.getIsVegan() : false)
                .param("dailyMenuId", dailyMenuId)
                .param("mealType", mealType.name())
                .update();
    }

    @Override
    @Transactional
    public void updateValidationStatus(Long menuId, boolean isValidated, LocalDateTime validatedAt) {
        String sql = """
            UPDATE daily_menus
            SET is_validated = :isValidated, validated_at = :validatedAt
            WHERE id = :menuId
            """;

        jdbcClient.sql(sql)
                .param("isValidated", isValidated)
                .param("validatedAt", validatedAt)
                .param("menuId", menuId)
                .update();
    }
}