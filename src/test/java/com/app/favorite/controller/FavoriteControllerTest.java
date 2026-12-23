package com.app.favorite.controller;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.app.favorite.entity.FavoriteMeal;
import com.app.favorite.service.FavoriteService;
import com.app.security.SecurityUser;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FavoriteControllerTest {

    private FavoriteService favoriteService;
    private RestTestClient restTestClient;

    @BeforeEach
    void setUp() {
        favoriteService = mock(FavoriteService.class);
        restTestClient = RestTestClient
                .bindToController(new FavoriteController(favoriteService))
                .configureServer(builder ->
                        builder.setCustomArgumentResolvers(
                                new AuthenticationPrincipalArgumentResolver()
                        )
                )
                .build();

        SecurityUser securityUser = new SecurityUser(
                42L,
                "alice",
                "alice@example.com",
                "password",
                "ROLE_USER"
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        securityUser,
                        null,
                        securityUser.getAuthorities()
                )
        );
    }

    @Test
    void shouldGetAuthenticatedUserFavorites() {
        FavoriteMeal favorite = new FavoriteMeal(101L, "Salade César", "salade.jpg");
        favorite.setId(7L);
        when(favoriteService.getAllFavorites(42L))
                .thenReturn(java.util.List.of(favorite));

        restTestClient.get()
                .uri("/api/favorites")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$[0].id").isEqualTo(7)
                .jsonPath("$[0].recipeId").isEqualTo(101)
                .jsonPath("$[0].title").isEqualTo("Salade César")
                .jsonPath("$[0].image").isEqualTo("salade.jpg");

        verify(favoriteService).getAllFavorites(42L);
    }

    @Test
    void shouldAddFavoriteWithPayload() {
        restTestClient.post()
                .uri("/api/favorites/101")
                        .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("title", "Salade César", "image", "salade.jpg"))
                .exchange()
                .expectStatus().isOk();

        verify(favoriteService)
                .addFavorite(42L, 101L, "Salade César", "salade.jpg");
    }

    @Test
    void shouldUseDefaultFavoriteValuesWhenPayloadIsMissing() {
        restTestClient.post()
                .uri("/api/favorites/101")
                .exchange()
                .expectStatus().isOk();

        verify(favoriteService)
                .addFavorite(42L, 101L, "Recette 101", "");
    }

    @Test
    void shouldRemoveFavorite() {
        restTestClient.delete()
                .uri("/api/favorites/101")
                .exchange()
                .expectStatus().isOk();

        verify(favoriteService).removeFavorite(42L, 101L);
    }
}
