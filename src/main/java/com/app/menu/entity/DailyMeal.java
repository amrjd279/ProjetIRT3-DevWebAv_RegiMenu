package com.app.menu.entity;

import com.app.menu.model.MealType;

/**
 * Modèle de domaine représentant un plat associé à un menu quotidien en base de données.
 * (Persistance gérée via Spring JdbcClient conformément au cahier des charges).
 */
public class DailyMeal {

    private Long id;
    private Long dailyMenuId;
    private Long externalRecipeId;
    private String title;
    private String imageUrl;
    private Integer readyInMinutes;
    private Boolean isVegetarian;
    private Boolean isVegan;
    private MealType mealType = MealType.LUNCH;

    public DailyMeal() {}

    public DailyMeal(Long externalRecipeId, String title, String imageUrl, Integer readyInMinutes, Boolean isVegetarian, Boolean isVegan) {
        this(externalRecipeId, title, imageUrl, readyInMinutes, isVegetarian, isVegan, MealType.LUNCH);
    }

    public DailyMeal(Long externalRecipeId, String title, String imageUrl, Integer readyInMinutes, Boolean isVegetarian, Boolean isVegan, MealType mealType) {
        this.externalRecipeId = externalRecipeId;
        this.title = title;
        this.imageUrl = imageUrl;
        this.readyInMinutes = readyInMinutes;
        this.isVegetarian = isVegetarian;
        this.isVegan = isVegan;
        this.mealType = (mealType != null) ? mealType : MealType.LUNCH;
    }

    public DailyMeal(Long id, Long dailyMenuId, Long externalRecipeId, String title, String imageUrl, Integer readyInMinutes, Boolean isVegetarian, Boolean isVegan) {
        this(id, dailyMenuId, externalRecipeId, title, imageUrl, readyInMinutes, isVegetarian, isVegan, MealType.LUNCH);
    }

    public DailyMeal(Long id, Long dailyMenuId, Long externalRecipeId, String title, String imageUrl, Integer readyInMinutes, Boolean isVegetarian, Boolean isVegan, MealType mealType) {
        this.id = id;
        this.dailyMenuId = dailyMenuId;
        this.externalRecipeId = externalRecipeId;
        this.title = title;
        this.imageUrl = imageUrl;
        this.readyInMinutes = readyInMinutes;
        this.isVegetarian = isVegetarian;
        this.isVegan = isVegan;
        this.mealType = (mealType != null) ? mealType : MealType.LUNCH;
    }

    public MealType getMealType() {
        return mealType;
    }

    public void setMealType(MealType mealType) {
        this.mealType = (mealType != null) ? mealType : MealType.LUNCH;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDailyMenuId() {
        return dailyMenuId;
    }

    public void setDailyMenuId(Long dailyMenuId) {
        this.dailyMenuId = dailyMenuId;
    }

    public Long getExternalRecipeId() {
        return externalRecipeId;
    }

    public void setExternalRecipeId(Long externalRecipeId) {
        this.externalRecipeId = externalRecipeId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Integer getReadyInMinutes() {
        return readyInMinutes;
    }

    public void setReadyInMinutes(Integer readyInMinutes) {
        this.readyInMinutes = readyInMinutes;
    }

    public Boolean getIsVegetarian() {
        return isVegetarian;
    }

    public void setIsVegetarian(Boolean isVegetarian) {
        this.isVegetarian = isVegetarian;
    }

    public Boolean getIsVegan() {
        return isVegan;
    }

    public void setIsVegan(Boolean isVegan) {
        this.isVegan = isVegan;
    }
}
