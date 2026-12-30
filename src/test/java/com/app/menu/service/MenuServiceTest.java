package com.app.menu.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.app.menu.RecipeGateway;
import com.app.menu.entity.DailyMeal;
import com.app.menu.entity.DailyMenu;
import com.app.menu.exception.MenuAlreadyValidatedException;
import com.app.menu.exception.NoRecipesFoundException;
import com.app.menu.model.MealDto;
import com.app.menu.model.MealType;
import com.app.menu.model.MealsResponseDto;
import com.app.menu.model.MenuHistoryDto;
import com.app.menu.repository.DailyMenuRepository;
import com.app.profile.entity.DietaryPreferences;
import com.app.profile.service.ProfileService;

@ExtendWith(MockitoExtension.class)
class MenuServiceTest {

    @Mock
    private RecipeGateway recipeGateway;

    @Mock
    private ProfileService profileService;

    @Mock
    private DailyMenuRepository dailyMenuRepository;

    @InjectMocks
    private MenuService menuService;

    @Test
    void shouldValidateTodayMenuSuccessfully() {
        Long userId = 42L;
        LocalDate today = LocalDate.now();

        DailyMeal meal = new DailyMeal(1L, 10L, 100L, "Salade César", "http://image.jpg", 15, true, false);
        DailyMenu existingMenu = new DailyMenu(10L, userId, today, LocalDateTime.now().minusHours(1), false, null, List.of(meal));

        when(dailyMenuRepository.findTopByMenuDateAndUserProfileIdOrderByGeneratedAtDesc(today, userId))
                .thenReturn(Optional.of(existingMenu));

        MealsResponseDto response = menuService.validateTodayMenu(userId);

        assertThat(response).isNotNull();
        assertThat(response.validated()).isTrue();
        assertThat(response.validatedAt()).isNotNull();
        assertThat(response.meals()).hasSize(1);
        assertThat(response.meals().get(0).title()).isEqualTo("Salade César");

        verify(dailyMenuRepository).updateValidationStatus(eq(10L), eq(true), any(LocalDateTime.class));
    }

    @Test
    void shouldBlockRegenerationWhenMenuIsAlreadyValidated() {
        Long userId = 42L;
        LocalDate today = LocalDate.now();

        DailyMenu validatedMenu = new DailyMenu(10L, userId, today, LocalDateTime.now(), true, LocalDateTime.now(), List.of());

        when(dailyMenuRepository.findTopByMenuDateAndUserProfileIdOrderByGeneratedAtDesc(today, userId))
                .thenReturn(Optional.of(validatedMenu));

        assertThatThrownBy(() -> menuService.regenerateTodayMenu(userId))
                .isInstanceOf(MenuAlreadyValidatedException.class)
                .hasMessageContaining("déjà validé");

        verifyNoInteractions(recipeGateway);
    }

    @Test
    void shouldRejectValidationForAnonymousUser() {
        assertThatThrownBy(() -> menuService.validateTodayMenu(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("L'utilisateur doit être connecté");

        verifyNoInteractions(dailyMenuRepository);
    }

    @Test
    void shouldGenerateThreeMealsWithDistinctMealTypes() {
        Long userId = 42L;
        when(dailyMenuRepository.findTopByMenuDateAndUserProfileIdOrderByGeneratedAtDesc(LocalDate.now(), userId))
                .thenReturn(Optional.empty());
        when(profileService.getPreferences(userId)).thenReturn(new DietaryPreferences());
        when(recipeGateway.getRandomRecipes(eq(1), anyList())).thenReturn(
                List.of(new MealDto(101L, "Pancakes", "img1", 15, true, false)),
                List.of(new MealDto(102L, "Salade", "img2", 20, true, true)),
                List.of(new MealDto(103L, "Saumon", "img3", 30, false, false))
        );

        MealsResponseDto response = menuService.regenerateTodayMenu(userId);

        assertThat(response.meals()).hasSize(3);
        assertThat(response.meals().get(0).mealType()).isEqualTo(MealType.BREAKFAST);
        assertThat(response.meals().get(1).mealType()).isEqualTo(MealType.LUNCH);
        assertThat(response.meals().get(2).mealType()).isEqualTo(MealType.DINNER);
        // Un appel par créneau ; le comptage est fait par SpoonacularUsageInterceptor, pas ici
        verify(recipeGateway, times(3)).getRandomRecipes(eq(1), anyList());
        verify(profileService, never()).incrementRequestCount(any(), anyInt());
    }

    @Test
    void shouldRegenerateSingleMealSlotSuccessfully() {
        Long userId = 42L;
        LocalDate today = LocalDate.now();
        DailyMeal breakfast = new DailyMeal(1L, 10L, 101L, "Pancakes", "img1", 15, true, false, MealType.BREAKFAST);
        DailyMeal lunch = new DailyMeal(2L, 10L, 102L, "Ancien Déjeuner", "img2", 20, true, false, MealType.LUNCH);
        DailyMeal dinner = new DailyMeal(3L, 10L, 103L, "Saumon", "img3", 30, false, false, MealType.DINNER);
        DailyMenu existingMenu = new DailyMenu(10L, userId, today, LocalDateTime.now(), false, null, List.of(breakfast, lunch, dinner));

        when(dailyMenuRepository.findTopByMenuDateAndUserProfileIdOrderByGeneratedAtDesc(today, userId))
                .thenReturn(Optional.of(existingMenu));
        when(profileService.getPreferences(userId)).thenReturn(new DietaryPreferences());
        when(recipeGateway.getRandomRecipes(eq(1), anyList()))
                .thenReturn(List.of(new MealDto(202L, "Nouveau Déjeuner", "img2_new", 25, true, true)));

        MealsResponseDto response = menuService.regenerateMealSlot(userId, MealType.LUNCH);

        assertThat(response.meals()).hasSize(3);
        assertThat(response.meals().get(0).title()).isEqualTo("Pancakes");
        assertThat(response.meals().get(1).title()).isEqualTo("Nouveau Déjeuner");
        assertThat(response.meals().get(1).mealType()).isEqualTo(MealType.LUNCH);
        assertThat(response.meals().get(2).title()).isEqualTo("Saumon");
        verify(dailyMenuRepository).replaceMealByType(eq(10L), eq(MealType.LUNCH), any(DailyMeal.class));
        verify(recipeGateway, times(1)).getRandomRecipes(eq(1), anyList());
        verify(profileService, never()).incrementRequestCount(any(), anyInt());
    }

    @Test
    void shouldBlockSlotRegenerationWhenMenuIsValidated() {
        Long userId = 42L;
        LocalDate today = LocalDate.now();
        DailyMenu validatedMenu = new DailyMenu(10L, userId, today, LocalDateTime.now(), true, LocalDateTime.now(), List.of());

        when(dailyMenuRepository.findTopByMenuDateAndUserProfileIdOrderByGeneratedAtDesc(today, userId))
                .thenReturn(Optional.of(validatedMenu));

        assertThatThrownBy(() -> menuService.regenerateMealSlot(userId, MealType.DINNER))
                .isInstanceOf(MenuAlreadyValidatedException.class);

        verifyNoInteractions(recipeGateway);
    }

    // ===== US 14 : historique des menus validés =====

    @Test
    void shouldReturnValidatedMenuHistory() {
        Long userId = 42L;
        LocalDate yesterday = LocalDate.now().minusDays(1);
        DailyMeal meal = new DailyMeal(1L, 10L, 100L, "Salade César", "http://image.jpg", 15, true, false);
        DailyMenu menu = new DailyMenu(10L, userId, yesterday, yesterday.atTime(8, 0), true, yesterday.atTime(12, 0), List.of(meal));

        when(dailyMenuRepository.findValidatedByUserProfileIdBefore(userId, LocalDate.now()))
                .thenReturn(List.of(menu));

        List<MenuHistoryDto> history = menuService.getValidatedMenuHistory(userId);

        assertThat(history).hasSize(1);
        assertThat(history.get(0).date()).isEqualTo(yesterday);
        assertThat(history.get(0).validatedAt()).isNotNull();
        assertThat(history.get(0).meals()).hasSize(1);
        assertThat(history.get(0).meals().get(0).title()).isEqualTo("Salade César");
        verifyNoInteractions(recipeGateway);
    }

    @Test
    void shouldRejectHistoryForAnonymousUser() {
        assertThatThrownBy(() -> menuService.getValidatedMenuHistory(null))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(dailyMenuRepository);
    }

    @Test
    void shouldThrowNoRecipesFoundAndNotSaveEmptyMenuWhenAllSlotsReturnEmpty() {
        Long userId = 42L;
        when(dailyMenuRepository.findTopByMenuDateAndUserProfileIdOrderByGeneratedAtDesc(LocalDate.now(), userId))
                .thenReturn(Optional.empty());
        when(profileService.getPreferences(userId)).thenReturn(new DietaryPreferences());
        when(recipeGateway.getRandomRecipes(eq(1), anyList())).thenReturn(List.of());

        assertThatThrownBy(() -> menuService.regenerateTodayMenu(userId))
                .isInstanceOf(NoRecipesFoundException.class)
                .hasMessageContaining("Aucune recette compatible");

        verify(recipeGateway, times(3)).getRandomRecipes(eq(1), anyList());
        verify(dailyMenuRepository, never()).save(any());
    }

    @Test
    void shouldThrowNoRecipesFoundWhenSlotRegenerationReturnsEmpty() {
        Long userId = 42L;
        LocalDate today = LocalDate.now();
        DailyMeal lunch = new DailyMeal(2L, 10L, 102L, "Salade", "img2", 20, true, false, MealType.LUNCH);
        DailyMenu existingMenu = new DailyMenu(10L, userId, today, LocalDateTime.now(), false, null, List.of(lunch));

        when(dailyMenuRepository.findTopByMenuDateAndUserProfileIdOrderByGeneratedAtDesc(today, userId))
                .thenReturn(Optional.of(existingMenu));
        when(profileService.getPreferences(userId)).thenReturn(new DietaryPreferences());
        when(recipeGateway.getRandomRecipes(eq(1), anyList())).thenReturn(List.of());

        assertThatThrownBy(() -> menuService.regenerateMealSlot(userId, MealType.LUNCH))
                .isInstanceOf(NoRecipesFoundException.class)
                .hasMessageContaining("Aucune recette compatible");

        verify(dailyMenuRepository, never()).replaceMealByType(any(), any(), any());
    }
}