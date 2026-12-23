package com.app.favorite.controller;

import com.app.favorite.entity.FavoriteMeal;
import com.app.favorite.service.FavoriteService;
import com.app.security.SecurityUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.RestTestClient;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.test.context.ActiveProfiles;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Test des contrôleurs REST avec RestTestClient (CDC 4.6 / Spring Boot 3.2.5).
 * Garde les tests MockMvc existants (SecurityIntegrationTest) et ajoute une couverture
 * RestTestClient pour le module Favorite.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class FavoriteControllerRestTestClientTest {

    @LocalServerPort
    private int port;

    @MockBean
    private FavoriteService favoriteService;

    @Autowired
    private RestTestClient restTestClient;

    /**
     * Configuration de test : désactive la sécurité réelle et injecte un SecurityUser factice
     * dans le contexte de sécurité via un Filter, afin que @AuthenticationPrincipal fonctionne.
     */
    @Configuration
    @EnableWebSecurity
    @Profile("test")
    static class TestSecurityConfig {

        @Bean
        public SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
            return http
                    .csrf(csrf -> csrf.disable())
                    .addFilterBefore(new TestAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class)
                    .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                    .build();
        }

        /**
         * Filter qui met un SecurityUser factice dans le SecurityContextHolder avant chaque requête.
         */
        static class TestAuthenticationFilter extends OncePerRequestFilter {
            @Override
            protected void doFilterInternal(
                    HttpServletRequest request,
                    HttpServletResponse response,
                    FilterChain filterChain) throws ServletException, IOException {
                SecurityUser user = new SecurityUser(
                        7L, "testuser", "testuser@regimenu.com", "hash", "ROLE_USER", "ACTIVE");
                SecurityContextHolder.getContext().setAuthentication(
                        new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                                user, null, user.getAuthorities()));
                filterChain.doFilter(request, response);
            }
        }
    }

    @Test
    void shouldReturnFavoritesForAuthenticatedUser() {
        // GIVEN
        List<FavoriteMeal> favorites = List.of(
                new FavoriteMeal(101L, "Pizza margherita", "https://img.com/101.jpg"),
                new FavoriteMeal(102L, "Salade césar", "https://img.com/102.jpg")
        );
        when(favoriteService.getAllFavorites(7L)).thenReturn(favorites);

        // WHEN + THEN
        restTestClient.get()
                .uri("/api/favorites")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].title").isEqualTo("Pizza margherita")
                .jsonPath("$[1].title").isEqualTo("Salade césar");
    }

    @Test
    void shouldAddFavoriteAndReturnOk() {
        // GIVEN
        when(favoriteService.addFavorite(7L, 201L, "Pâtes carbonara", "https://img.com/201.jpg"))
                .thenReturn(null);

        // WHEN + THEN
        restTestClient.post()
                .uri("/api/favorites/201")
                .body("{\"title\":\"Pâtes carbonara\",\"image\":\"https://img.com/201.jpg\"}")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void shouldRemoveFavoriteAndReturnOk() {
        // GIVEN
        when(favoriteService.removeFavorite(7L, 301L)).thenReturn(null);

        // WHEN + THEN
        restTestClient.delete()
                .uri("/api/favorites/301")
                .exchange()
                .expectStatus().isOk();
    }
}
