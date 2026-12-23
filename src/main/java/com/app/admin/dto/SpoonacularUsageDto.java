package com.app.admin.dto;

import java.time.LocalDate;

/**
 * Consommation Spoonacular globale.
 *
 * @param date                jour concerné par {@code requestCountToday}
 * @param timeZone            fuseau horaire qui délimite ce jour
 * @param requestCountToday   appels du jour, tous utilisateurs et visiteurs confondus
 * @param withoutAccountToday part du jour sans compte associé (visiteurs et comptes supprimés)
 * @param requestCountTotal   cumul, jamais remis à zéro
 */
public record SpoonacularUsageDto(
        LocalDate date,
        String timeZone,
        int requestCountToday,
        int withoutAccountToday,
        int requestCountTotal
) {
}