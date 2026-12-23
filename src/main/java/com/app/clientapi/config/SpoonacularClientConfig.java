package com.app.clientapi.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import com.app.clientapi.usage.SpoonacularUsageInterceptor;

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
}