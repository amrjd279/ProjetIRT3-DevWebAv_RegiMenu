package com.app.favorite.controller;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.app.favorite.entity.FavoriteMeal;
import com.app.favorite.service.FavoriteService;
import com.app.security.SecurityUser;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FavoriteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FavoriteService favoriteService;

    @Test
    void shouldGetAuthenticatedUserFavorites() throws Exception {
        FavoriteMeal favorite = new FavoriteMeal(101L, "Salade César", "salade.jpg");
        favorite.setId(7L);
        org.mockito.Mockito.when(favoriteService.getAllFavorites(42L)).thenReturn(List.of(favorite));

        mockMvc.perform(get("/api/favorites")
                        .with(authentication(authenticatedUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].recipeId").value(101))
                .andExpect(jsonPath("$[0].title").value("Salade César"))
                .andExpect(jsonPath("$[0].image").value("salade.jpg"));

        org.mockito.Mockito.verify(favoriteService).getAllFavorites(42L);
    }

    @Test
    void shouldAddFavoriteWithPayload() throws Exception {
        mockMvc.perform(post("/api/favorites/101")
                        .with(authentication(authenticatedUser()))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Salade César",
                                  "image": "salade.jpg"
                                }
                                """))
                .andExpect(status().isOk());

        org.mockito.Mockito.verify(favoriteService)
                .addFavorite(42L, 101L, "Salade César", "salade.jpg");
    }

    @Test
    void shouldUseDefaultFavoriteValuesWhenPayloadIsMissing() throws Exception {
        mockMvc.perform(post("/api/favorites/101")
                        .with(authentication(authenticatedUser()))
                        .with(csrf()))
                .andExpect(status().isOk());

        org.mockito.Mockito.verify(favoriteService)
                .addFavorite(42L, 101L, "Recette 101", "");
    }

    @Test
    void shouldRemoveFavorite() throws Exception {
        mockMvc.perform(delete("/api/favorites/101")
                        .with(authentication(authenticatedUser()))
                        .with(csrf()))
                .andExpect(status().isOk());

        org.mockito.Mockito.verify(favoriteService).removeFavorite(42L, 101L);
    }

    private UsernamePasswordAuthenticationToken authenticatedUser() {
        SecurityUser securityUser = new SecurityUser(
                42L,
                "alice",
                "alice@example.com",
                "password",
                "ROLE_USER"
        );
        return new UsernamePasswordAuthenticationToken(
                securityUser,
                null,
                securityUser.getAuthorities()
        );
    }
}
