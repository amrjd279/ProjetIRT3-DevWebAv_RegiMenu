package com.app.clientapi.usage;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.app.profile.service.ProfileService;

/**
 * Comptabilise les appels envoyés à Spoonacular.
 *
 * Règle de date : une journée va de 00:00 à 23:59 UTC, quel que soit le fuseau du serveur,
 * pour suivre la remise à zéro du quota Spoonacular (minuit UTC).
 */
@Service
public class SpoonacularUsageService {

    public static final ZoneId USAGE_ZONE = ZoneOffset.UTC;

    private final SpoonacularUsageRepository usageRepository;
    private final ProfileService profileService;
    private final Clock clock;

    @Autowired
    public SpoonacularUsageService(SpoonacularUsageRepository usageRepository, ProfileService profileService) {
        this(usageRepository, profileService, Clock.systemUTC());
    }

    SpoonacularUsageService(SpoonacularUsageRepository usageRepository, ProfileService profileService, Clock clock) {
        this.usageRepository = usageRepository;
        this.profileService = profileService;
        this.clock = clock;
    }

    /**
     * Enregistre un appel dans le compteur du jour et dans le cumul de l'utilisateur.
     * Transaction indépendante : l'appel reste compté même si la génération du menu échoue ensuite.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordCall(Long userProfileId) {
        usageRepository.insertCall(today(), userProfileId);
        if (userProfileId != null) {
            profileService.incrementRequestCount(userProfileId);
        }
    }

    public LocalDate today() {
        return LocalDate.ofInstant(clock.instant(), USAGE_ZONE);
    }

    @Transactional(readOnly = true)
    public int countToday() {
        return usageRepository.countByDate(today());
    }

    @Transactional(readOnly = true)
    public Map<Long, Integer> countTodayByUser() {
        return usageRepository.countByUserForDate(today());
    }

    @Transactional(readOnly = true)
    public int countWithoutUser() {
        return usageRepository.countWithoutUser();
    }
}