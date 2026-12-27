package com.app.clientapi.config;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import com.app.clientapi.usage.SpoonacularUsageInterceptor;
import com.app.menu.model.MealDetailDto;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;

@Configuration
public class SpoonacularClientConfig {

    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Value("${spoonacular.api.base-url:https://api.spoonacular.com}")
    private String baseUrl;

    @Bean
    public RestClient spoonacularRestClientInstance(
            RestClient.Builder builder,
            SpoonacularUsageInterceptor usageInterceptor) {
        return builder
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .requestInterceptor(usageInterceptor)
                .build();
    }

    @Bean
    public Cache<Long, MealDetailDto> recipeDetailCache(
            @Value("${spoonacular.cache.recipe-details.ttl:24h}") Duration ttl,
            @Value("${spoonacular.cache.recipe-details.max-size:200}") long maxSize) {
        return buildRecipeDetailCache(ttl, maxSize, Ticker.systemTicker());
    }

    /**
     * Construit le cache en mémoire des détails de recettes.
     * En mémoire uniquement : il repart à vide au redémarrage du service et expire chaque entrée après le TTL.
     */
    public static Cache<Long, MealDetailDto> buildRecipeDetailCache(Duration ttl, long maxSize, Ticker ticker) {
        return Caffeine.newBuilder()
                .expireAfterWrite(ttl)
                .maximumSize(maxSize)
                .ticker(ticker)
                .build();
    }
}