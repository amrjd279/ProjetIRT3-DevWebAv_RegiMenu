# Projet Développement Web Avancée - RegiMenu

## Description

RegiMenu est une application web de gestion de menus et de recettes. Elle permet aux utilisateurs de consulter des repas, rechercher des informations sur des recettes via Spoonacular, gérer leurs préférences alimentaires, conserver leurs favoris et consulter l'historique de leurs menus.

L'application comprend également un espace d'administration pour gérer les comptes utilisateurs.

## Technologies

- **Backend** : Java 17, Spring Boot 3, Spring Security, JWT, Spring Modulith, Spring JDBC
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
$env:JWT_SECRET="une_cle_secrete_d'au_moins_32_caracteres"
```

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

Puis remplissez les valeurs nécessaires dans `.env`, notamment `SPOONACULAR_API_KEY`.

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