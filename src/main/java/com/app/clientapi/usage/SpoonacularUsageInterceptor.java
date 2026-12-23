package com.app.clientapi.usage;

import java.io.IOException;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.app.security.SecurityUser;

import jakarta.annotation.PreDestroy;

/**
 * Compte chaque requête HTTP envoyée à Spoonacular, y compris celles qui reçoivent une erreur
 * (quota épuisé, recette introuvable...). Une requête qui n'a pas pu joindre Spoonacular n'est pas comptée.
 *
 * L'écriture en base se fait sur un thread dédié : la requête en cours occupe déjà une connexion,
 * en demander une seconde bloquerait l'application quand beaucoup d'utilisateurs arrivent ensemble.
 */
@Component
public class SpoonacularUsageInterceptor implements ClientHttpRequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(SpoonacularUsageInterceptor.class);

    private final SpoonacularUsageService usageService;
    private final ExecutorService recorder = Executors.newSingleThreadExecutor();

    public SpoonacularUsageInterceptor(SpoonacularUsageService usageService) {
        this.usageService = usageService;
    }

    /** À l'arrêt du serveur, termine les écritures en attente pour ne perdre aucun appel. */
    @PreDestroy
    void flushPendingCalls() throws InterruptedException {
        recorder.shutdown();
        if (!recorder.awaitTermination(10, TimeUnit.SECONDS)) {
            log.warn("Des appels Spoonacular n'ont pas pu être comptabilisés avant l'arrêt");
        }
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        ClientHttpResponse response;
        try {
            response = execution.execute(request, body);
        } catch (ConnectException | UnknownHostException e) {
            throw e;
        } catch (IOException e) {
            // La requête est partie mais la réponse n'est pas arrivée (délai dépassé, coupure)
            recordCall();
            throw e;
        }
        recordCall();
        return response;
    }

    private void recordCall() {
        Long userId = currentUserId(); // à lire ici : le contexte de sécurité est propre au thread de la requête
        recorder.execute(() -> {
            try {
                usageService.recordCall(userId);
            } catch (RuntimeException e) {
                log.error("Appel Spoonacular non comptabilisé", e);
            }
        });
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser user) {
            return user.getId();
        }
        return null;
    }
}