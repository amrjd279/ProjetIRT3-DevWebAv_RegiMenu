package com.app.clientapi;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import org.springframework.web.client.RestClient;

import com.app.clientapi.config.SpoonacularClientConfig;
import com.app.clientapi.mapper.RecipeMapper;
import com.app.clientapi.usage.SpoonacularUsageInterceptor;
import com.app.clientapi.usage.SpoonacularUsageService;
import com.app.menu.model.MealDetailDto;
import com.app.security.SecurityUser;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Ticker;

/**
 * Tests du cache des détails de recettes Spoonacular (US 20).
 */
class SpoonacularRecipeCacheTest {

    private static final String VALID_RECIPE_JSON = """
            {
              "id": 716429,
              "title": "Pasta with Garlic",
              "image": "https://img.spoonacular.com/recipes/716429.jpg",
              "readyInMinutes": 45,
              "servings": 2,
              "vegetarian": true,
              "vegan": false,
              "glutenFree": false,
              "dairyFree": true,
              "summary": "Delicious pasta.",
              "instructions": "Cook pasta.",
              "sourceUrl": "https://example.com/pasta",
              "extendedIngredients": [
                { "id": 11215, "name": "garlic", "original": "2 cloves garlic", "amount": 2.0, "unit": "cloves" }
              ],
              "dishTypes": ["main course"]
            }
            """;

    private static final String INCOMPLETE_NO_INGREDIENTS_JSON = """
            {
              "id": 999,
              "title": "Incomplete Recipe",
              "extendedIngredients": []
            }
            """;

    private static final String INCOMPLETE_BLANK_TITLE_JSON = """
            {
              "id": 998,
              "title": "   ",
              "extendedIngredients": [
                { "id": 1, "name": "salt", "original": "1 pinch salt", "amount": 1.0, "unit": "pinch" }
              ]
            }
            """;

    private SpoonacularUsageService usageService;
    private SpoonacularUsageInterceptor interceptor;
    private MockRestServiceServer spoonacular;
    private AtomicLong currentTimeNanos;
    private Cache<Long, MealDetailDto> cache;
    private SpoonacularRestClient client;

    @BeforeEach
    void setUp() {
        usageService = mock(SpoonacularUsageService.class);
        interceptor = new SpoonacularUsageInterceptor(usageService);
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://spoonacular.test")
                .requestInterceptor(interceptor);
        spoonacular = MockRestServiceServer.bindTo(builder).build();

        currentTimeNanos = new AtomicLong(0L);
        Ticker fakeTicker = currentTimeNanos::get;
        cache = SpoonacularClientConfig.buildRecipeDetailCache(Duration.ofHours(24), 200, fakeTicker);
        client = new SpoonacularRestClient(builder.build(), new RecipeMapper(), "secret-api-key", cache);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldServeSecondAccessFromCacheWithoutExternalCallOrUsageIncrement() throws Exception {
        logIn(42L);
        spoonacular.expect(ExpectedCount.once(), requestTo("https://spoonacular.test/recipes/716429/information?apiKey=secret-api-key"))
                .andRespond(withSuccess(VALID_RECIPE_JSON, MediaType.APPLICATION_JSON));

        MealDetailDto first = client.getRecipeDetails(716429L);
        MealDetailDto second = client.getRecipeDetails(716429L);

        spoonacular.verify();
        assertThat(second).isEqualTo(first);
        assertThat(second.title()).isEqualTo("Pasta with Garlic");
        assertThat(second.extendedIngredients()).hasSize(1);

        verify(usageService, timeout(2000).times(1)).recordCall(42L);
    }

    @Test
    void shouldCallExternalApiAgainAfterTtlExpiration() throws Exception {
        logIn(42L);
        spoonacular.expect(ExpectedCount.times(2), requestTo("https://spoonacular.test/recipes/716429/information?apiKey=secret-api-key"))
                .andRespond(withSuccess(VALID_RECIPE_JSON, MediaType.APPLICATION_JSON));

        client.getRecipeDetails(716429L);

        // Avance l'horloge au-delà du TTL de 24h
        currentTimeNanos.addAndGet(Duration.ofHours(24).plusSeconds(1).toNanos());

        client.getRecipeDetails(716429L);

        spoonacular.verify();
        verify(usageService, timeout(2000).times(2)).recordCall(42L);
    }

    @Test
    void shouldNotCacheUpstreamErrors() throws Exception {
        logIn(42L);
        spoonacular.expect(ExpectedCount.once(), requestTo("https://spoonacular.test/recipes/716429/information?apiKey=secret-api-key"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        spoonacular.expect(ExpectedCount.once(), requestTo("https://spoonacular.test/recipes/716429/information?apiKey=secret-api-key"))
                .andRespond(withSuccess(VALID_RECIPE_JSON, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.getRecipeDetails(716429L))
                .isInstanceOf(SpoonacularApiException.class);
        assertThat(cache.getIfPresent(716429L)).isNull();

        MealDetailDto recovered = client.getRecipeDetails(716429L);
        assertThat(recovered.title()).isEqualTo("Pasta with Garlic");

        spoonacular.verify();
        verify(usageService, timeout(2000).times(2)).recordCall(42L);
    }

    @Test
    void shouldNotCacheIncompleteResponsesWithoutIngredientsOrTitle() {
        spoonacular.expect(ExpectedCount.times(2), requestTo("https://spoonacular.test/recipes/999/information?apiKey=secret-api-key"))
                .andRespond(withSuccess(INCOMPLETE_NO_INGREDIENTS_JSON, MediaType.APPLICATION_JSON));
        spoonacular.expect(ExpectedCount.times(2), requestTo("https://spoonacular.test/recipes/998/information?apiKey=secret-api-key"))
                .andRespond(withSuccess(INCOMPLETE_BLANK_TITLE_JSON, MediaType.APPLICATION_JSON));

        client.getRecipeDetails(999L);
        client.getRecipeDetails(999L);
        client.getRecipeDetails(998L);
        client.getRecipeDetails(998L);

        assertThat(cache.getIfPresent(999L)).isNull();
        assertThat(cache.getIfPresent(998L)).isNull();
        spoonacular.verify();
    }

    @Test
    void shouldRespectConfiguredMaxSize() {
        Cache<Long, MealDetailDto> boundedCache =
                SpoonacularClientConfig.buildRecipeDetailCache(Duration.ofHours(24), 2, currentTimeNanos::get);
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://spoonacular.test")
                .requestInterceptor(interceptor);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        SpoonacularRestClient boundedClient =
                new SpoonacularRestClient(builder.build(), new RecipeMapper(), "secret-api-key", boundedCache);

        server.expect(ExpectedCount.once(), requestTo("https://spoonacular.test/recipes/1/information?apiKey=secret-api-key"))
                .andRespond(withSuccess(recipeJson(1L, "One"), MediaType.APPLICATION_JSON));
        server.expect(ExpectedCount.once(), requestTo("https://spoonacular.test/recipes/2/information?apiKey=secret-api-key"))
                .andRespond(withSuccess(recipeJson(2L, "Two"), MediaType.APPLICATION_JSON));
        server.expect(ExpectedCount.once(), requestTo("https://spoonacular.test/recipes/3/information?apiKey=secret-api-key"))
                .andRespond(withSuccess(recipeJson(3L, "Three"), MediaType.APPLICATION_JSON));

        boundedClient.getRecipeDetails(1L);
        boundedClient.getRecipeDetails(2L);
        boundedClient.getRecipeDetails(3L);
        boundedCache.cleanUp();

        assertThat(boundedCache.estimatedSize()).isLessThanOrEqualTo(2L);
        server.verify();
    }

    private String recipeJson(long id, String title) {
        return """
                {
                  "id": %d,
                  "title": "%s",
                  "extendedIngredients": [
                    { "id": 1, "name": "salt", "original": "1 pinch salt", "amount": 1.0, "unit": "pinch" }
                  ]
                }
                """.formatted(id, title);
    }

    private void logIn(Long userId) {
        SecurityUser user = new SecurityUser(userId, "jeanne", "jeanne@regimenu.com", "hash", "ROLE_USER");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }
}
