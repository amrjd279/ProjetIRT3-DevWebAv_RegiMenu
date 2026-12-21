package com.app.menu.model;

/**
 * DTO interne représentant un plat dans le domaine Menu,
 * exposé aux consommateurs (ex: frontend React).
 */
public record MealDto(
        Long id,
        String title,
        String imageUrl,
        Integer readyInMinutes,
        Boolean isVegetarian,
        Boolean isVegan,
        MealType mealType
) {
    public MealDto(Long id, String title, String imageUrl, Integer readyInMinutes, Boolean isVegetarian, Boolean isVegan) {
        this(id, title, imageUrl, readyInMinutes, isVegetarian, isVegan, null);
    }

    public MealDto withMealType(MealType mealType) {
        return new MealDto(id, title, imageUrl, readyInMinutes, isVegetarian, isVegan, mealType);
    }
}
