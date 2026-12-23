package com.app.clientapi.usage;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.anything;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import com.app.clientapi.SpoonacularApiException;
import com.app.clientapi.SpoonacularRestClient;
import com.app.clientapi.mapper.RecipeMapper;
import com.app.security.SecurityUser;

/**
 * Vérifie que le compteur suit les requêtes HTTP envoyées à Spoonacular (serveur simulé).
 */
class SpoonacularUsageInterceptorTest {

    private static final String NO_RECIPE = "{\"recipes\": []}";

    private final SpoonacularUsageService usageService = mock(SpoonacularUsageService.class);
    private MockRestServiceServer spoonacular;
    private SpoonacularRestClient client;
    private SpoonacularUsageInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new SpoonacularUsageInterceptor(usageService);
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://spoonacular.test")
                .requestInterceptor(interceptor);
        spoonacular = MockRestServiceServer.bindTo(builder).build();
        client = new SpoonacularRestClient(builder.build(), new RecipeMapper(), "test-key");
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldCountOneCallEvenWhenNoMealIsReturned() throws Exception {
        logIn(42L);
        spoonacular.expect(anything()).andRespond(withSuccess(NO_RECIPE, MediaType.APPLICATION_JSON));

        assertThat(client.getRandomRecipes(1, List.of("vegan"))).isEmpty();

        interceptor.flushPendingCalls();
        verify(usageService).recordCall(42L);
    }

    @Test
    void shouldCountOneCallWhateverTheNumberOfRequestedMeals() throws Exception {
        logIn(42L);
        spoonacular.expect(anything()).andRespond(withSuccess(NO_RECIPE, MediaType.APPLICATION_JSON));

        client.getRandomRecipes(5, List.of());

        interceptor.flushPendingCalls();
        verify(usageService, times(1)).recordCall(42L);
    }

    @Test
    void shouldCountVisitorCallsWithoutUser() throws Exception {
        spoonacular.expect(ExpectedCount.times(2), anything())
                .andRespond(withSuccess(NO_RECIPE, MediaType.APPLICATION_JSON));

        client.getRandomRecipes(1, List.of());
        client.getRandomRecipes(1, List.of());

        interceptor.flushPendingCalls();
        verify(usageService, times(2)).recordCall(null);
    }

    @Test
    void shouldCountCallsAnsweredWithAnError() throws Exception {
        logIn(42L);
        spoonacular.expect(anything()).andRespond(withStatus(HttpStatus.PAYMENT_REQUIRED));

        assertThatThrownBy(() -> client.getRecipeDetails(1L)).isInstanceOf(SpoonacularApiException.class);

        interceptor.flushPendingCalls();
        verify(usageService).recordCall(42L);
    }

    @Test
    void shouldCountCallsWhoseResponseNeverArrived() throws Exception {
        logIn(42L);
        spoonacular.expect(anything()).andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertThatThrownBy(() -> client.getRecipeDetails(1L)).isInstanceOf(ResourceAccessException.class);

        interceptor.flushPendingCalls();
        verify(usageService).recordCall(42L);
    }

    @Test
    void shouldNotCountCallsThatCouldNotReachSpoonacular() throws Exception {
        logIn(42L);
        spoonacular.expect(anything()).andRespond(withException(new ConnectException("Connection refused")));

        assertThatThrownBy(() -> client.getRecipeDetails(1L)).isInstanceOf(ResourceAccessException.class);

        interceptor.flushPendingCalls();
        verify(usageService, never()).recordCall(any());
    }

    @Test
    void shouldStillReturnRecipesWhenCountingFails() throws Exception {
        doThrow(new IllegalStateException("base indisponible")).when(usageService).recordCall(any());
        spoonacular.expect(anything()).andRespond(withSuccess(NO_RECIPE, MediaType.APPLICATION_JSON));

        assertThat(client.getRandomRecipes(1, List.of())).isEmpty();
        interceptor.flushPendingCalls();
    }

    private void logIn(Long userId) {
        SecurityUser user = new SecurityUser(userId, "jeanne", "jeanne@regimenu.com", "hash", "ROLE_USER");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }
}