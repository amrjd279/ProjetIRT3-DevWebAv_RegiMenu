package com.app.clientapi;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import static org.assertj.core.api.Assertions.assertThat;

class SpoonacularApiExceptionTest {

    private final SpoonacularApiExceptionHandler exceptionHandler = new SpoonacularApiExceptionHandler();

    @Test
    void shouldReportQuotaExhaustionAsTooManyRequests() {
        var quotaError = exceptionHandler.handleSpoonacularApiException(
                SpoonacularApiException.fromUpstreamStatus(HttpStatusCode.valueOf(402)));
        var rateLimitError = exceptionHandler.handleSpoonacularApiException(
                SpoonacularApiException.fromUpstreamStatus(HttpStatusCode.valueOf(429)));

        assertThat(quotaError.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(quotaError.getBody().get("message")).contains("quota");
        assertThat(rateLimitError.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void shouldReportInvalidApiKeyAsServiceUnavailableRatherThanUnauthorized() {
        var response = exceptionHandler.handleSpoonacularApiException(
                SpoonacularApiException.fromUpstreamStatus(HttpStatusCode.valueOf(401)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody().get("message")).contains("SPOONACULAR_API_KEY");
    }
}
