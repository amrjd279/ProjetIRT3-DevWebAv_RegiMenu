package com.app.menu.model;

/**
 * Créneaux de repas d'une journée alimentaire.
 */
public enum MealType {
    BREAKFAST("breakfast"),
    LUNCH("lunch,main course"),
    DINNER("dinner,main course");

    private final String spoonacularTag;

    MealType(String spoonacularTag) {
        this.spoonacularTag = spoonacularTag;
    }

    public String getSpoonacularTag() {
        return spoonacularTag;
    }
}
