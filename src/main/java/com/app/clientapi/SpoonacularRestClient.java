package com.app.clientapi;

import com.app.clientapi.config.SpoonacularClientConfig;
import com.app.clientapi.dto.SpoonacularRecipeDetailDto;
import com.app.clientapi.dto.SpoonacularResponseDto;
import com.app.clientapi.mapper.RecipeMapper;
import com.app.menu.RecipeGateway;
import com.app.menu.model.MealDetailDto;
import com.app.menu.model.MealDto;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Ticker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;

/**
 * Implémentation de RecipeGateway basée sur le RestClient de Spring Boot 3.2+.
 */
@Component
public class SpoonacularRestClient implements RecipeGateway {

    private static final Logger log = LoggerFactory.getLogger(SpoonacularRestClient.class);

    private final RestClient restClient;
    private final RecipeMapper recipeMapper;
    private final String apiKey;
    private final Cache<Long, MealDetailDto> recipeDetailCache;

    public SpoonacularRestClient(
            RestClient restClient,
            RecipeMapper recipeMapper,
            String apiKey) {
        this(
                restClient,
                recipeMapper,
                apiKey,
                SpoonacularClientConfig.buildRecipeDetailCache(Duration.ofHours(24), 200, Ticker.systemTicker())
        );
    }

    @Autowired
    public SpoonacularRestClient(
            @Qualifier("spoonacularRestClientInstance") RestClient restClient,
            RecipeMapper recipeMapper,
            @Value("${spoonacular.api.key}") String apiKey,
            @Qualifier("recipeDetailCache") Cache<Long, MealDetailDto> recipeDetailCache) {
        this.restClient = restClient;
        this.recipeMapper = recipeMapper;
        this.apiKey = apiKey;
        this.recipeDetailCache = recipeDetailCache;
    }

    @Override
    public List<MealDto> getRandomRecipes(int count, List<String> tags) {
        String tagsParam = (tags != null && !tags.isEmpty()) ? String.join(",", tags) : null;
        log.info("Appel externe Spoonacular pour récupérer {} recettes (tags: {})...", count, tagsParam);

        SpoonacularResponseDto rawResponse = restClient.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder
                            .path("/recipes/random")
                            .queryParam("number", count)
                            .queryParam("apiKey", apiKey);
                    if (tagsParam != null && !tagsParam.isBlank()) {
                        builder.queryParam("tags", tagsParam);
                    }
                    return builder.build();
                })
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    log.warn("Erreur Spoonacular [{}] lors de la récupération des recettes.", response.getStatusCode());
                    throw SpoonacularApiException.fromUpstreamStatus(response.getStatusCode());
                })
                .body(SpoonacularResponseDto.class);

        log.info("Recettes reçues avec succès depuis Spoonacular. Conversion via RecipeMapper...");
        return recipeMapper.toMealDtoList(rawResponse);
    }

    @Override
    public MealDetailDto getRecipeDetails(Long id) {
        if (id != null) {
            MealDetailDto cached = recipeDetailCache.getIfPresent(id);
            if (cached != null) {
                log.debug("Détails de la recette id={} servis depuis le cache.", id);
                return cached;
            }
        }

        log.info("Appel externe Spoonacular pour récupérer les détails de la recette id={}...", id);

        SpoonacularRecipeDetailDto rawResponse = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/recipes/{id}/information")
                        .queryParam("apiKey", apiKey)
                        .build(id))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    log.warn("Erreur Spoonacular [{}] lors de la récupération de la recette id={}.",
                            response.getStatusCode(), id);
                    throw SpoonacularApiException.fromUpstreamStatus(response.getStatusCode());
                })
                .body(SpoonacularRecipeDetailDto.class);

        log.info("Détails reçus pour la recette id={}. Conversion via RecipeMapper...", id);
        MealDetailDto detail = recipeMapper.toMealDetailDto(rawResponse);
        if (isCacheable(id, detail)) {
            recipeDetailCache.put(id, detail);
        }
        return detail;
    }

    private boolean isCacheable(Long requestedId, MealDetailDto detail) {
        return requestedId != null
                && detail != null
                && detail.id() != null
                && detail.title() != null
                && !detail.title().isBlank()
                && detail.extendedIngredients() != null
                && !detail.extendedIngredients().isEmpty();
    }
}
