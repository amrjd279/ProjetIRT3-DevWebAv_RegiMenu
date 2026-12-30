package com.app.menu.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Exception métier levée lorsqu'aucune recette compatible n'est retournée
 * pour les préférences et allergies actuelles de l'utilisateur.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class NoRecipesFoundException extends RuntimeException {

    public NoRecipesFoundException(String message) {
        super(message);
    }
}
