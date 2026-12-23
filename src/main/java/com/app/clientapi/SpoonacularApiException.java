package com.app.clientapi;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

public class SpoonacularApiException extends RuntimeException {

    private final HttpStatus status;

    private SpoonacularApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static SpoonacularApiException fromUpstreamStatus(HttpStatusCode upstreamStatus) {
        int statusCode = upstreamStatus.value();

        if (statusCode == 402 || statusCode == 429) {
            return new SpoonacularApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Le quota de l’API Spoonacular est épuisé. Réessayez plus tard ou configurez une autre clé API."
            );
        }
        if (statusCode == 401 || statusCode == 403) {
            return new SpoonacularApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "La clé de l’API Spoonacular est invalide ou désactivée. Vérifiez la configuration SPOONACULAR_API_KEY."
            );
        }
        if (statusCode == 404) {
            return new SpoonacularApiException(HttpStatus.NOT_FOUND, "Cette recette est introuvable dans Spoonacular.");
        }
        if (upstreamStatus.is5xxServerError()) {
            return new SpoonacularApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "L’API Spoonacular est temporairement indisponible. Réessayez plus tard."
            );
        }
        return new SpoonacularApiException(
                HttpStatus.BAD_GATEWAY,
                "L’API Spoonacular n’a pas pu traiter la demande."
        );
    }

    public HttpStatus getStatus() {
        return status;
    }
}
