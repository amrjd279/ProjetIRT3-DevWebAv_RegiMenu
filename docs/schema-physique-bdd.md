# Schéma physique de la base de données

Ce document décrit le schéma physique de la base de données relationnelle **RegiMenu** (compatible **PostgreSQL** en production et **H2** en développement/test), défini dans [schema.sql](../src/main/resources/schema.sql) et manipulé exclusivement via **Spring JdbcClient** (sans JPA).

## Diagramme Entité-Relation (MLD / Physique)

```mermaid
erDiagram
    user_profiles {
        BIGINT id PK "IDENTITY"
        VARCHAR_255 username UK "NOT NULL"
        VARCHAR_255 email UK "NOT NULL"
        VARCHAR_255 password_hash
        VARCHAR_50 role "NOT NULL DEFAULT 'ROLE_USER'"
        BOOLEAN allergy_peanut "DEFAULT FALSE"
        BOOLEAN allergy_dairy "DEFAULT FALSE"
        BOOLEAN allergy_gluten "DEFAULT FALSE"
        BOOLEAN allergy_egg "DEFAULT FALSE"
        BOOLEAN allergy_seafood "DEFAULT FALSE"
        BOOLEAN is_vegetarian "DEFAULT FALSE"
        BOOLEAN is_vegan "DEFAULT FALSE"
        BOOLEAN is_gluten_free "DEFAULT FALSE"
        BOOLEAN is_lactose_free "DEFAULT FALSE"
        INT request_count "DEFAULT 0"
        VARCHAR_32 status "NOT NULL DEFAULT 'ACTIVE'"
        TIMESTAMP created_at "DEFAULT CURRENT_TIMESTAMP"
    }

    daily_menus {
        BIGINT id PK "IDENTITY"
        BIGINT user_profile_id "NULL pour visiteur"
        DATE menu_date "NOT NULL"
        TIMESTAMP generated_at "DEFAULT CURRENT_TIMESTAMP"
        BOOLEAN is_validated "DEFAULT FALSE"
        TIMESTAMP validated_at
    }

    daily_meals {
        BIGINT id PK "IDENTITY"
        BIGINT daily_menu_id FK "NOT NULL"
        BIGINT external_recipe_id "NOT NULL"
        VARCHAR_500 title "NOT NULL"
        VARCHAR_1000 image_url
        INT ready_in_minutes
        BOOLEAN is_vegetarian "DEFAULT FALSE"
        BOOLEAN is_vegan "DEFAULT FALSE"
        VARCHAR_20 meal_type "NOT NULL DEFAULT 'LUNCH'"
    }

    favorite_meals {
        BIGINT id PK "IDENTITY"
        BIGINT user_profile_id FK "NOT NULL"
        BIGINT recipe_id "NOT NULL"
        VARCHAR_255 title "NOT NULL"
        VARCHAR_512 image
    }

    spoonacular_calls {
        BIGINT id PK "IDENTITY"
        DATE usage_date "NOT NULL (IDX)"
        BIGINT user_profile_id FK "NULL possible"
    }

    daily_menus ||--o{ daily_meals : "fk_daily_meal_menu (ON DELETE CASCADE)"
    user_profiles ||--o{ favorite_meals : "fk_favorite_user_profile (ON DELETE CASCADE)"
    user_profiles |o--o{ spoonacular_calls : "fk_spoonacular_call_user_profile (ON DELETE SET NULL)"
```

## Détail des tables, contraintes et index

| Table | Clé primaire | Clés étrangères / Contraintes | Rôle métier |
| :--- | :--- | :--- | :--- |
| `user_profiles` | `id` (`BIGINT IDENTITY`) | `UNIQUE(username)`, `UNIQUE(email)` | Comptes utilisateurs, rôles (`ROLE_USER` / `ROLE_ADMIN`), statut (`ACTIVE` / `SUSPENDED`), préférences alimentaires, allergies et compteur d'appels. |
| `daily_menus` | `id` (`BIGINT IDENTITY`) | `user_profile_id` (`NULL` pour un visiteur anonyme) | En-tête du menu du jour généré, état de validation (`is_validated`, `validated_at`). |
| `daily_meals` | `id` (`BIGINT IDENTITY`) | `fk_daily_meal_menu` (`daily_menu_id` → `daily_menus.id`, `ON DELETE CASCADE`) | Plats associés à un menu du jour (`BREAKFAST`, `LUNCH`, `DINNER`). |
| `favorite_meals` | `id` (`BIGINT IDENTITY`) | `fk_favorite_user_profile` (`user_profile_id` → `user_profiles.id`, `ON DELETE CASCADE`), `uq_favorite_user_recipe` (`UNIQUE(user_profile_id, recipe_id)`) | Recettes enregistrées en favoris par utilisateur (sans doublon). |
| `spoonacular_calls` | `id` (`BIGINT IDENTITY`) | `fk_spoonacular_call_user_profile` (`user_profile_id` → `user_profiles.id`, `ON DELETE SET NULL`), index `idx_spoonacular_calls_usage_date` (`usage_date`) | Journalisation des appels HTTP externes vers Spoonacular par jour UTC et par utilisateur (conservé même après suppression de compte). |
