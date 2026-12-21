package com.app.clientapi;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class SpoonacularApiExceptionHandler {

    @ExceptionHandler(SpoonacularApiException.class)
    public ResponseEntity<Map<String, String>> handleSpoonacularApiException(SpoonacularApiException exception) {
        return ResponseEntity.status(exception.getStatus())
                .body(Map.of("message", exception.getMessage()));
    }
}
