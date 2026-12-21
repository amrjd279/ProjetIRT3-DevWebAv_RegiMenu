package com.app.menu.model;

import java.time.LocalDate;
import java.util.List;

/**
 * Un menu validé d'un jour passé, renvoyé par GET /api/meals/history (US 14 / v1.0).
 */
public record MenuHistoryDto(
        LocalDate date,
        String validatedAt,
        List<MealDto> meals
) {}