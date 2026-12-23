package com.app.favorite.service;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.app.favorite.entity.FavoriteMeal;
import com.app.favorite.repository.FavoriteJdbcRepository;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock
    private FavoriteJdbcRepository favoriteJdbcRepository;

    @InjectMocks
    private FavoriteService favoriteService;

    @Test
    void shouldReturnAllFavoritesForUser() {
        FavoriteMeal favorite = new FavoriteMeal(101L, "Salade César", "salade.jpg");
        favorite.setId(7L);
        when(favoriteJdbcRepository.findAll(42L)).thenReturn(List.of(favorite));

        List<FavoriteMeal> result = favoriteService.getAllFavorites(42L);

        assertThat(result).containsExactly(favorite);
        verify(favoriteJdbcRepository).findAll(42L);
        verifyNoMoreInteractions(favoriteJdbcRepository);
    }

    @Test
    void shouldDelegateFavoriteCreation() {
        favoriteService.addFavorite(42L, 101L, "Salade César", "salade.jpg");

        verify(favoriteJdbcRepository).save(42L, 101L, "Salade César", "salade.jpg");
        verifyNoMoreInteractions(favoriteJdbcRepository);
    }

    @Test
    void shouldDelegateFavoriteRemoval() {
        favoriteService.removeFavorite(42L, 101L);

        verify(favoriteJdbcRepository).deleteByRecipeId(42L, 101L);
        verifyNoMoreInteractions(favoriteJdbcRepository);
    }
}
