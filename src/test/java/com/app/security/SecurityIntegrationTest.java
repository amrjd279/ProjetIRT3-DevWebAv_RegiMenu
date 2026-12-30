package com.app.security;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatusCode;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.app.clientapi.SpoonacularApiException;
import com.app.menu.model.MealsResponseDto;
import com.app.menu.service.MenuService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
/**
 * Tests d'intégration de la chaîne Spring Security + JWT
 * (1/3 implémenté, 2/3 à compléter par l'étudiant).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @MockitoBean
    private MenuService menuService;

    @Test
    void shouldAllowPublicHomeMenuAndRejectUnauthenticatedRegenerate() throws Exception {
        when(menuService.getTodayMenu(null)).thenReturn(new MealsResponseDto(List.of()));

        // Route publique : doit répondre 200 OK sans jeton
        mockMvc.perform(get("/api/meals/today"))
                .andExpect(status().isOk());

        // Route protégée : doit répondre 401 Unauthorized sans jeton
        mockMvc.perform(post("/api/meals/regenerate"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void shouldRegisterLoginAndAccessAuthenticatedEndpoint() throws Exception {
        // Étape 1 : Register
        String registerJson = """
                {
                    "username": "testuser",
                    "email": "testuser@regimenu.com",
                    "password": "password"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                .contentType("application/json")
                .content(registerJson))
                .andExpect(status().isCreated());

        // Étape 2 : Login
        String loginJson = """
                {
                    "identifier": "testuser@regimenu.com",
                    "password": "password"
                }
                """;

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                .contentType("application/json")
                .content(loginJson))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // Extraire le token
        ObjectMapper objectMapper = new ObjectMapper();
        JsonNode jsonNode = objectMapper.readTree(loginResponse);
        String token = jsonNode.get("token").asText();

        // Étape 3 : Accéder à l'endpoint authentifié
        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void shouldForbidAdminEndpointForStandardUser() throws Exception {
        // Étape 1 : Register un utilisateur standard
        String registerJson = """
                {
                    "username": "standarduser",
                    "email": "standarduser@regimenu.com",
                    "password": "password"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                .contentType("application/json")
                .content(registerJson))
                .andExpect(status().isCreated());

        // Étape 2 : Login
        String loginJson = """
                {
                    "identifier": "standarduser@regimenu.com",
                    "password": "password"
                }
                """;

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                .contentType("application/json")
                .content(loginJson))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // Extraire le token
        ObjectMapper objectMapper = new ObjectMapper();
        JsonNode jsonNode = objectMapper.readTree(loginResponse);
        String token = jsonNode.get("token").asText();

        // Étape 3 : Vérifier que le compte standard est refusé
        mockMvc.perform(get("/api/admin/users")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/spoonacular-usage")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowCorsForLocalhostAndRenderOriginsAndRejectUnauthorizedOrigin() throws Exception {
        when(menuService.getTodayMenu(null)).thenReturn(new MealsResponseDto(List.of()));

        // Origine localhost (Vite) autorisée
        mockMvc.perform(get("/api/meals/today").header("Origin", "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        // Origine Render (production et PR previews) autorisée
        mockMvc.perform(get("/api/meals/today").header("Origin", "https://projetirt3-frontend.onrender.com"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://projetirt3-frontend.onrender.com"));

        // Origine tierce non autorisée : rejetée immédiatement en 403 Forbidden par le CorsFilter
        mockMvc.perform(get("/api/meals/today").header("Origin", "https://unauthorized-domain.com"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldProtectProfileAndFavoritesEndpointsFromUnauthenticatedAccess() throws Exception {
        // GET /api/profile sans token -> 401
        mockMvc.perform(get("/api/profile"))
                .andExpect(status().isUnauthorized());

        // GET /api/favorites sans token -> 401
        mockMvc.perform(get("/api/favorites"))
                .andExpect(status().isUnauthorized());

        // POST /api/favorites/{id} sans token -> 401
        mockMvc.perform(post("/api/favorites/101"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowAdminAccessForAdminRole() throws Exception {
        String registerJson = """
                {
                    "username": "adminuser",
                    "email": "adminuser@regimenu.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                .contentType("application/json")
                .content(registerJson))
                .andExpect(status().isCreated());

        jdbcClient.sql("UPDATE user_profiles SET role = 'ROLE_ADMIN' WHERE username = 'adminuser'")
                .update();

        String loginJson = """
                {
                    "identifier": "adminuser",
                    "password": "password123"
                }
                """;

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                .contentType("application/json")
                .content(loginJson))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        ObjectMapper objectMapper = new ObjectMapper();
        String adminToken = objectMapper.readTree(loginResponse).get("token").asText();

        // Accès autorisé à la route d'administration réservée à ROLE_ADMIN
        mockMvc.perform(get("/api/admin/users")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // US 17 : consommation Spoonacular globale
        mockMvc.perform(get("/api/admin/spoonacular-usage")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeZone").value("UTC"))
                .andExpect(jsonPath("$.requestCountToday").isNumber())
                .andExpect(jsonPath("$.requestCountTotal").isNumber());
    }

    @Test
    void shouldRejectAuthenticationForSuspendedUser() throws Exception {
        // 1. Inscription d'un utilisateur
        String registerJson = """
                {
                    "username": "blockeduser",
                    "email": "blocked@regimenu.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                .contentType("application/json")
                .content(registerJson))
                .andExpect(status().isCreated());

        // 2. Suspension du compte en base de données
        jdbcClient.sql("UPDATE user_profiles SET status = 'SUSPENDED' WHERE username = 'blockeduser'")
                .update();

        // 3. Tentative de connexion : rejetée avec 401 car isEnabled() renvoie false
        String loginJson = """
                {
                    "identifier": "blockeduser",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                .contentType("application/json")
                .content(loginJson))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectUnauthenticatedMenuHistoryRequest() throws Exception {
        // US 14 : /api/meals/history ne doit pas être rendu public par la règle "/api/meals/*"
        mockMvc.perform(get("/api/meals/history"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnQuotaErrorWithoutTreatingItAsAnExpiredSession() throws Exception {
        when(menuService.getMealDetails(42L, null))
                .thenThrow(SpoonacularApiException.fromUpstreamStatus(HttpStatusCode.valueOf(402)));

        mockMvc.perform(get("/api/meals/42"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message").value(containsString("quota")));
    }

    @Test
    void shouldNotExposeAnInvalidSpoonacularKeyAsAnAuthenticationError() throws Exception {
        when(menuService.getMealDetails(42L, null))
                .thenThrow(SpoonacularApiException.fromUpstreamStatus(HttpStatusCode.valueOf(401)));

        mockMvc.perform(get("/api/meals/42"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(containsString("SPOONACULAR_API_KEY")));
    }

    @Test
    void shouldRequireAuthenticationForDevelopmentToolsWhenDisabled() throws Exception {
        mockMvc.perform(get("/h2-console"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRateLimitRepeatedFailedLoginsWithoutLockingAccountForOtherIps() throws Exception {
        String registerJson = """
                {
                    "username": "ratelimituser",
                    "email": "ratelimit@regimenu.com",
                    "password": "StrongPassword123!"
                }
                """;
        mockMvc.perform(post("/api/auth/register")
                .contentType("application/json")
                .content(registerJson))
                .andExpect(status().isCreated());

        String badLoginJson = """
                {
                    "identifier": "ratelimituser",
                    "password": "WrongPassword"
                }
                """;
        String goodLoginJson = """
                {
                    "identifier": "ratelimituser",
                    "password": "StrongPassword123!"
                }
                """;

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                    .header("X-Forwarded-For", "198.51.100.50")
                    .contentType("application/json")
                    .content(badLoginJson))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                .header("X-Forwarded-For", "198.51.100.50")
                .contentType("application/json")
                .content(goodLoginJson))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.message").value(containsString("Trop de tentatives")));

        // L'utilisateur légitime depuis une autre IP n'est pas verrouillé
        mockMvc.perform(post("/api/auth/login")
                .header("X-Forwarded-For", "203.0.113.77")
                .contentType("application/json")
                .content(goodLoginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}