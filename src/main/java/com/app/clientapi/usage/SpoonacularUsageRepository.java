package com.app.clientapi.usage;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Journal des appels envoyés à Spoonacular : une ligne par appel.
 * Une simple insertion évite tout conflit entre deux appels simultanés.
 */
@Repository
public class SpoonacularUsageRepository {

    private final JdbcClient jdbcClient;

    public SpoonacularUsageRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /**
     * @param userProfileId utilisateur à l'origine de l'appel, ou null pour un visiteur
     */
    public void insertCall(LocalDate usageDate, Long userProfileId) {
        jdbcClient.sql("""
                INSERT INTO spoonacular_calls (usage_date, user_profile_id)
                VALUES (:usageDate, :userProfileId)
                """)
                .param("usageDate", usageDate)
                .param("userProfileId", userProfileId, java.sql.Types.BIGINT)
                .update();
    }

    public int countByDate(LocalDate usageDate) {
        return jdbcClient.sql("SELECT COUNT(*) FROM spoonacular_calls WHERE usage_date = :usageDate")
                .param("usageDate", usageDate)
                .query(Integer.class)
                .single();
    }

    /** Nombre d'appels du jour pour chaque utilisateur en ayant effectué au moins un. */
    public Map<Long, Integer> countByUserForDate(LocalDate usageDate) {
        Map<Long, Integer> counts = new HashMap<>();
        jdbcClient.sql("""
                SELECT user_profile_id, COUNT(*) AS calls
                FROM spoonacular_calls
                WHERE usage_date = :usageDate AND user_profile_id IS NOT NULL
                GROUP BY user_profile_id
                """)
                .param("usageDate", usageDate)
                .query(rs -> {
                    counts.put(rs.getLong("user_profile_id"), rs.getInt("calls"));
                });
        return counts;
    }

    /** Appels sans compte associé (visiteurs et comptes supprimés), toutes dates confondues. */
    public int countWithoutUser() {
        return jdbcClient.sql("SELECT COUNT(*) FROM spoonacular_calls WHERE user_profile_id IS NULL")
                .query(Integer.class)
                .single();
    }
}