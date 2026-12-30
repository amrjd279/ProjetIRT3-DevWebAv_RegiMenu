# Projet Développement Web Avancée - RegiMenu

## Description

RegiMenu est une application web de gestion de menus et de recettes. Elle permet aux utilisateurs de consulter des repas, rechercher des informations sur des recettes via Spoonacular, gérer leurs préférences alimentaires, conserver leurs favoris et consulter l'historique de leurs menus.

L'application comprend également un espace d'administration pour gérer les comptes utilisateurs.

## Technologies

- **Backend** : Java 17, Spring Boot 4, Spring Security, JWT, Spring Modulith, Spring JDBC, Spring Cache, Caffeine
- **Base de données** : H2 pour le développement local et PostgreSQL avec Docker
- **API externe** : Spoonacular
- **Frontend** : React 19, React Router, Axios, Vite
- **Conteneurisation** : Docker et Docker Compose
- **Documentation API** : Swagger/OpenAPI
- **Tests** : JUnit et Spring Boot Test

## Installation

### Prérequis

- Java 17
- Maven
- Node.js et npm
- Docker Desktop (optionnel, pour PostgreSQL)

### Backend

Depuis la racine du projet :

```bash
mvn clean install
```

Pour utiliser l'API Spoonacular, renseignez votre clé dans une variable d'environnement :

```bash
# Windows PowerShell
$env:SPOONACULAR_API_KEY="votre_cle_api"
$env:JWT_SECRET = node -p "require('crypto').randomBytes(48).toString('base64')"
```

Le secret JWT est obligatoire et ne possède plus de valeur de repli dans la configuration générale. Génère une valeur aléatoire forte, garde-la dans ton environnement local et ne la committe jamais. Pour le lancement local, copie `src/main/resources/application-local.yml.example` vers `application-local.yml` ; ce dernier est ignoré par Git. Ce profil local active explicitement Swagger et H2, désactivés par défaut.

La route `/api/auth/login` applique une limitation temporaire des tentatives en mémoire (5 échecs par couple IP/identifiant et 20 par IP sur 15 minutes par défaut, configurables via `LOGIN_RATE_LIMIT_MAX_ATTEMPTS_PER_KEY`, `LOGIN_RATE_LIMIT_MAX_ATTEMPTS_PER_IP` et `LOGIN_RATE_LIMIT_WINDOW`) afin de prévenir le brute-force sans verrouiller les comptes utilisateurs.

Le compte administrateur initial est facultatif. Pour le créer au premier démarrage, configure `ADMIN_BOOTSTRAP_USERNAME`, `ADMIN_BOOTSTRAP_EMAIL` et `ADMIN_BOOTSTRAP_PASSWORD` dans l'environnement ; le mot de passe doit contenir au moins 12 caractères. Le compte n'est créé que s'il n'existe pas déjà. Après le premier démarrage, retire ces variables de bootstrap de l'environnement. Aucun identifiant administrateur par défaut n'est créé.

Si la base a déjà été utilisée avec l'ancienne version, l'utilisateur administrateur créé auparavant reste présent : ce changement ne supprime pas les comptes existants. Après avoir provisionné et vérifié un nouvel administrateur, sauvegarde la base puis vérifie/supprime uniquement l'ancien compte par défaut avec un accès SQL contrôlé :

```sql
SELECT id FROM user_profiles
WHERE username = 'admin' AND email = 'admin@regimenu.com' AND role = 'ROLE_ADMIN';

DELETE FROM user_profiles
WHERE username = 'admin' AND email = 'admin@regimenu.com' AND role = 'ROLE_ADMIN';
```

Ne supprime pas ce compte si ses identifiants ont été repris pour un compte légitime ; dans ce cas, réinitialise son mot de passe avec une valeur unique et forte.

### Frontend

```bash
cd frontend
npm install
```

L'URL du backend peut être configurée dans le frontend via la variable `VITE_API_BASE_URL`. Par défaut, elle utilise `http://localhost:8081/api`.

## Lancement

### Mode local avec H2

Dans un premier terminal, lancez le backend :

```bash
mvn spring-boot:run
```

Dans un second terminal, lancez le frontend :

```bash
cd frontend
npm run dev
```

Accès aux services :

- Application : http://localhost:5173
- API backend : http://localhost:8081/api
- Documentation Swagger : http://localhost:8081/swagger-ui/index.html
- Console H2 : http://localhost:8081/h2-console

### Avec PostgreSQL via Docker

Copiez le modèle des variables d'environnement :

```bash
copy .env.example .env
```

Puis remplissez les valeurs nécessaires dans `.env`, notamment `SPOONACULAR_API_KEY` et `JWT_SECRET`. Le secret JWT doit être une valeur aléatoire d'au moins 32 octets ; `docker compose --profile app up` refuse de démarrer le backend si elle manque. Ne réutilise pas une clé de développement en production. Configure le profil `postgres` en production et n'y active pas le profil `local`.

Lancez PostgreSQL :

```bash
docker compose up db
```

Puis lancez le backend avec le profil PostgreSQL :

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Dans un second terminal :

```bash
cd frontend
npm run dev
```

Le backend peut également être lancé avec toute son infrastructure Docker :

```bash
docker compose --profile app up --build
```

Dans ce mode, l'API reste disponible sur http://localhost:8081/api.

## Membres du binôme

- Amr Jaddad est le **développeur 2**
- Bastien Jonniaux est le **développeur 1**