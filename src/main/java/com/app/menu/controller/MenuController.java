package com.app.menu.controller;

import java.util.List;

import com.app.menu.model.MealType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.app.menu.model.MealDetailDto;
import com.app.menu.model.MealDto;
import com.app.menu.model.MealsResponseDto;
import com.app.menu.model.MenuHistoryDto;
import com.app.menu.service.MenuService;
import com.app.security.SecurityUser;

/**
 * Contrôleur REST exposant les endpoints du module Menu.
 */
@RestController
@RequestMapping("/api/meals")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class MenuController {

    private static final Logger log = LoggerFactory.getLogger(MenuController.class);

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    /**
     * Endpoint GET /api/meals/today (v0.2)
     * Récupère le menu du jour persistant au refresh.
     * Si déjà généré en base aujourd'hui, aucun appel Spoonacular n'est effectué.
     */
    @GetMapping("/today")
    public ResponseEntity<MealsResponseDto> getTodayMeals(
            @AuthenticationPrincipal SecurityUser currentUser) {
        Long userId = (currentUser != null) ? currentUser.getId() : null;
        log.info("Requête GET /api/meals/today reçue pour userId={}", userId);
        MealsResponseDto response = menuService.getTodayMenu(userId);
        return ResponseEntity.ok(response);
    }

    /**
     * Endpoint POST /api/meals/regenerate (v0.2)
     * Bouton explicite pour recalculer 3 nouveaux repas selon les préférences du profil utilisateur.
     */
    @PostMapping("/regenerate")
    public ResponseEntity<MealsResponseDto> regenerateMeals(
            @AuthenticationPrincipal SecurityUser currentUser) {
        Long userId = (currentUser != null) ? currentUser.getId() : null;
        log.info("Requête POST /api/meals/regenerate reçue pour userId={}", userId);
        MealsResponseDto response = menuService.regenerateTodayMenu(userId);
        return ResponseEntity.ok(response);
    }

    /**
     * Endpoint POST /api/meals/regenerate/{mealType} (US 15)
     * Régénère uniquement le plat correspondant au créneau (BREAKFAST, LUNCH, DINNER).
     */
    @PostMapping("/regenerate/{mealType}")
    public ResponseEntity<MealsResponseDto> regenerateMealSlot(
            @PathVariable("mealType") MealType mealType,
            @AuthenticationPrincipal SecurityUser currentUser) {
        Long userId = (currentUser != null) ? currentUser.getId() : null;
        log.info("Requête POST /api/meals/regenerate/{} reçue pour userId={}", mealType, userId);
        MealsResponseDto response = menuService.regenerateMealSlot(userId, mealType);
        return ResponseEntity.ok(response);
    }

    /**
     * Endpoint POST /api/meals/today/validate (v1.0)
     * Permet à l'utilisateur connecté d'entériner son choix du jour (verrouillage de la suggestion).
     */
    @PostMapping("/today/validate")
    public ResponseEntity<MealsResponseDto> validateTodayMenu(
            @AuthenticationPrincipal SecurityUser currentUser) {
        Long userId = (currentUser != null) ? currentUser.getId() : null;
        log.info("Requête POST /api/meals/today/validate reçue pour userId={}", userId);
        MealsResponseDto response = menuService.validateTodayMenu(userId);
        return ResponseEntity.ok(response);
    }

    /**
     * Endpoint GET /api/meals/history (v1.0 - US 14)
     * Historique des menus validés des jours précédents pour l'utilisateur connecté,
     * du plus récent au plus ancien.
     */
    @GetMapping("/history")
    public ResponseEntity<List<MenuHistoryDto>> getMenuHistory(
            @AuthenticationPrincipal SecurityUser currentUser) {
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        log.info("Requête GET /api/meals/history reçue pour userId={}", currentUser.getId());
        return ResponseEntity.ok(menuService.getValidatedMenuHistory(currentUser.getId()));
    }

    /**
     * Endpoint GET /api/meals/random (Compatibilité v0.1)
     * Récupère une liste de repas aléatoires.
     */
    @GetMapping("/random")
    public ResponseEntity<MealsResponseDto> getRandomMeals(
            @RequestParam(name = "count", defaultValue = "3") int count,
            @AuthenticationPrincipal SecurityUser currentUser) {
        log.info("Requête GET /api/meals/random reçue pour count={}", count);

        Long userId = (currentUser != null) ? currentUser.getId() : null;
        List<MealDto> meals = menuService.getRandomMenuSuggestions(count, userId);
        return ResponseEntity.ok(new MealsResponseDto(meals));
    }

    /**
     * Endpoint GET /api/meals/{id} (et alias /api/meals/{id}/information)
     * Récupère les détails complets d'une recette pour la page détail (ingrédients, instructions, etc.).
     */
    @GetMapping({ "/{id}", "/{id}/information" })
    public ResponseEntity<MealDetailDto> getMealDetails(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal SecurityUser currentUser) {
        log.info("Requête GET /api/meals/{} reçue pour les détails", id);

        Long userId = (currentUser != null) ? currentUser.getId() : null;
        MealDetailDto detail = menuService.getMealDetails(id, userId);
        return ResponseEntity.ok(detail);
    }
}