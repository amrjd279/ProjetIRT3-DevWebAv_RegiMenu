# Répartition des Modules & Responsabilités - RegiMenuApp

Ce document récapitule l'attribution des modules backend, des écrans frontend, de l'infrastructure et des tests entre les deux développeurs du projet (**Dev 1** : Bastien Jonniaux / `BastienJonniaux` et **Dev 2** : `amrjd279`).

---

## 1. Architecture Backend (`src/main/java/com/app/`)

| Module / Dossier | Responsable | Périmètre & Responsabilités |
| :--- | :--- | :--- |
| **`clientapi/`** | **Dev 1** | Passerelle réseau vers l'API Spoonacular (`SpoonacularRestClient`), configuration `RestClient` et couche Anti-Corruption (`RecipeMapper`). |
| **`menu/`** | **Dev 1** | Cœur métier de génération et persistance des menus quotidiens (`MenuService`, `MenuController`, `DailyMenuJdbcRepository`), validation/verrouillage du menu (`MenuAlreadyValidatedException`) et évolution vers les créneaux (Petit-déjeuner, Déjeuner, Dîner). |
| **`security/`** | **Dev 1** | Socle transversal Spring Security Stateless + JWT (`SecurityConfig`, `JwtAuthFilter`, `JwtService`, `AuthController`, `AdminSeeder`, configuration CORS). |
| **`profile/`** | **Dev 2** | Gestion du profil utilisateur, des régimes alimentaires et des allergies (`ProfileController`, `ProfileService`, `UserProfileJdbcRepository`, `DietaryPreferences`). |
| **`favorite/`** | **Dev 2** | Gestion des recettes favorites persistées en base (`FavoriteController`, `FavoriteService`, `FavoriteJdbcRepository`). |
| **`admin/`** | **Dev 2** | Supervision des comptes, suivi de consommation API (`requestCount`), suspension et suppression d'utilisateurs (`AdminController`, `AdminService`). |

---

## 2. Frontend React (`frontend/src/`)

| Fichier / Composant | Responsable | Périmètre & Responsabilités |
| :--- | :--- | :--- |
| **`pages/Home.jsx` & `Home.css`** | **Partagé (Dev 2 & Dev 1)** | Socle de la page d'accueil par Dev 2 ; intégration de la validation/verrouillage du menu et des créneaux de repas par Dev 1. |
| **`pages/RecipeDetail.jsx`** | **Dev 2** | Affichage détaillé d'une recette (ingrédients, temps, instructions). |
| **`pages/Profile.jsx`** | **Dev 2** | Formulaire de gestion des régimes alimentaires et des allergies. |
| **`pages/Favoris.jsx`** | **Dev 2** | Affichage et gestion de la liste des recettes favorites. |
| **`pages/Historique.jsx`** | **Dev 2** | Historique des recettes/menus validés (migration du `localStorage` vers l'API backend `GET /api/meals/history` en v1.0). |
| **`pages/Admin.jsx`** | **Dev 2** | Tableau de bord d'administration (audit des requêtes API, suspension/suppression). |
| **`pages/Login.jsx` & `Register.jsx`** | **Dev 2** | Écrans de connexion et d'inscription avec gestion des erreurs et messages de session. |
| **`components/Navbar.jsx` & `MealCard.jsx`** | **Dev 2** | Barre de navigation conditionnelle (visiteur / connecté / admin) et carte de repas. |
| **`services/api.js`** | **Partagé (Dev 2 & Dev 1)** | Client Axios, intercepteurs JWT, endpoints Auth/Profil/Favoris/Admin (Dev 2) et endpoints Menu/Validation (Dev 1). |

---

## 3. Infrastructure, Base de Données & Tests

| Domaine | Responsable | Détails |
| :--- | :--- | :--- |
| **Base de données & Docker** | **Dev 1** | Script `schema.sql` (H2 & PostgreSQL), `docker-compose.yml` PostgreSQL, profil `application-postgres.yml`. |
| **Déploiement Cloud** | **Dev 1** | Déploiement du backend Spring Boot et de la base PostgreSQL sur **Render**. |
| **Tests d'architecture & métier** | **Dev 1** | Tests Spring Modulith (`ModularityTests.java`) et tests unitaires métier (`MenuServiceTest.java`). |
| **Tests d'intégration sécurité** | **Partagé (Dev 1 & Dev 2)** | `SecurityIntegrationTest.java` (authentification, rôles, CORS, comptes suspendus). |

---

## 4. Chantiers restants pour la v1.0

* **Dev 1 (Module `menu` & `clientapi`)** : Structurer le menu quotidien en 3 créneaux réalistes (`BREAKFAST`, `LUNCH`, `DINNER`) via les tags Spoonacular et permettre la régénération ciblée plat par plat (`POST /api/meals/regenerate/{mealType}`).
* **Dev 2 (Module `Historique`)** : Exposer `GET /api/meals/history` pour renvoyer les menus validés des jours précédents depuis PostgreSQL et brancher `Historique.jsx` dessus.
