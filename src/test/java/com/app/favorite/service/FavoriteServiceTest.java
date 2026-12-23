package com.app.favorite.service;

import com.app.favorite.entity.FavoriteMeal;
import com.app.favorite.repository.FavoriteJdbcRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires du module Favorite avec Mockito (CDC 4.6 / US 18).
 * Isole FavoriteService de sa dépendance FavoriteJdbcRepository.
 */
@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock
    private FavoriteJdbcRepository favoriteJdbcRepository;

    @InjectMocks
    private FavoriteService favoriteService;

    @Test
    void shouldGetAllFavoritesForUser() {
        // GIVEN
        Long userId = 7L;
        List<FavoriteMeal> expected = List.of(
                new FavoriteMeal(101L, "Pizza", "https://img.com/101.jpg"),
                new FavoriteMeal(102L, "Salade", "https://img.com/102.jpg")
        );
        when(favoriteJdbcRepository.findAll(userId)).thenReturn(expected);

        // WHEN
        List<FavoriteMeal> result = favoriteService.getAllFavorites(userId);

        // THEN
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getTitle()).isEqualTo("Pizza");
        verify(favoriteJdbcRepository).findAll(userId);
    }

    @Test
    void shouldAddFavoriteDelegatingToRepository() {
        // GIVEN
        Long userId = 7L;
        Long recipeId = 201L;
        String title = "Pâtes carbonara";
        String image = "https://img.com/201.jpg";

        // WHEN
        favoriteService.addFavorite(userId, recipeId, title, image);

        // THEN
        verify(favoriteJdbcRepository).save(userId, recipeId, title, image);
    }

    @Test
    void shouldRemoveFavoriteDelegatingToRepository() {
        // GIVEN
        Long userId = 7L;
        Long recipeId = 301L;

        // WHEN
        favoriteService.removeFavorite(userId, recipeId);

        // THEN
        verify(favoriteJdbcRepository).deleteByRecipeId(userId, recipeId);
    }
}
