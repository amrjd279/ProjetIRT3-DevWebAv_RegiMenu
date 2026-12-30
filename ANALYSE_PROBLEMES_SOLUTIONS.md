# Analyse des Problèmes Rencontrés et Solutions Apportées

Ce document retrace les principaux défis techniques, architecturaux et fonctionnels rencontrés lors du développement de **RegiMenuApp**, ainsi que les solutions mises en place pour les résoudre durablement.

---

## 1. Conflit de port PostgreSQL en environnement local

### Le problème
Lors du lancement de la base de données PostgreSQL via Docker Compose, la connexion depuis le backend échouait systématiquement avec une erreur d'authentification (`password authentication failed for user "regimenu"`), alors que les identifiants étaient corrects.

### L'origine
Un service PostgreSQL natif déjà installé sur la machine Windows écoutait sur le port par défaut `5432` et interceptait les connexions destinées au conteneur Docker.

### La solution
Le port exposé par le conteneur Docker a été déplacé sur `5434` (et mis à jour dans la configuration du profil PostgreSQL), permettant de faire cohabiter les deux instances sans conflit.

---

## 2. Blocages CORS entre le Frontend et le Backend déployé (Render)

### Le problème
Une fois le backend déployé sur Render, les requêtes envoyées depuis le frontend (en local ou depuis un hébergement externe) étaient bloquées par le navigateur avec une erreur de politique *Same-Origin* (CORS).

### L'origine
La configuration CORS par défaut de Spring Boot ne couvrait pas les origines dynamiques de production (Render, Vercel) ni la chaîne complète des filtres de Spring Security.

### La solution
Mise en place d'une configuration `CorsConfigurationSource` centralisée directement dans `SecurityConfig`, autorisant explicitement les origines locales (`localhost`), le domaine Render et les déploiements `*.vercel.app`, tout en conservant le blocage (`403 Forbidden`) pour toute origine non autorisée.

---

## 3. Incompatibilité de version Java dans IntelliJ (Java 25 vs Java 17)

### Le problème
Alors que le projet cible **Java 17**, l'exécution des tests depuis le panneau Maven d'IntelliJ provoquait 7 erreurs sur les tests d'intégration (`Mockito cannot mock this class`), ainsi que des échecs de suppression de dossiers lors du `mvn clean` sous Windows.

### L'origine
IntelliJ utilisait par défaut un JDK 25 installé sur le poste pour exécuter Maven. ByteBuddy (utilisé par Mockito) ne supportait pas encore le bytecode de Java 25.

### La solution
Configuration du *Maven Runner* et du *Project SDK* d'IntelliJ sur **Temurin JDK 17**, rétablissant immédiatement le passage à 100 % de la suite de tests.

---

## 4. Transaction en lecture seule sur PostgreSQL (`cannot execute UPDATE in a read-only transaction`)

### Le problème
En production sur Render, lorsqu'un utilisateur connecté cliquait sur le détail d'une recette, une erreur serveur survenait et l'utilisateur se faisait déconnecter.

### L'origine
La méthode de récupération des détails d'une recette était annotée `@Transactional(readOnly = true)`. Or, elle appelait également la méthode chargée d'incrémenter le compteur de requêtes API (`UPDATE user_profiles SET request_count = ...`). PostgreSQL interdit strictement toute écriture SQL dans une transaction marquée en lecture seule.

### La solution
Suppression de l'attribut `readOnly = true` sur cette méthode afin qu'elle hérite d'une transaction classique en lecture-écriture.

---

## 5. Sécurité, rôles et déconnexions inattendues côté Frontend

### Les problèmes
1. **Onglet Administration visible pour tous** : Un utilisateur standard (`ROLE_USER`) voyait le lien *Administration* dans la barre de navigation. En cliquant dessus, l'API renvoyait une erreur d'autorisation, et l'intercepteur Axios interprétait cette erreur comme une session expirée, déconnectant l'utilisateur.
2. **Mélange de jetons (Tokens)** : Basculer le frontend entre le backend local (H2) et Render (PostgreSQL) avec un ancien token JWT en cache provoquait également des déconnexions immédiates avec le message *"Votre session a expiré"*.
3. **Compteur de requêtes inactif** : Le champ `requestCount` affiché dans le tableau de bord administrateur restait à `0` car aucune méthode n'incrémentait réellement la colonne lors des appels à Spoonacular.

### Les solutions
- Restriction de l'affichage du lien *Administration* aux seuls utilisateurs ayant le rôle `ROLE_ADMIN` côté frontend, et vérification stricte `hasRole("ADMIN")` côté backend.
- Branchement effectif de l'incrémentation de `requestCount` lors des appels externes (génération de menu et détails de recette).
- Utilisation d'une fenêtre de navigation privée ou vidage du `localStorage` lors des changements d'environnement (Local vs Render).

---

## 6. Conflits de schéma SQL et de fusion Git lors du travail en parallèle

### Le problème
Lors de fusions simultanées de branches, des colonnes comme `role` ont été ajoutées en double dans `schema.sql`, et des conflits sont apparus dans `MenuService` et `MenuController` entre le développement de l'historique (US 14) et celui des créneaux de repas (US 15).

### La solution
- Utilisation systématique de clauses SQL idempotentes (`ADD COLUMN IF NOT EXISTS`) compatibles à la fois avec H2 (tests) et PostgreSQL (production).
- Résolution manuelle des conflits en conservant les deux fonctionnalités, validée par l'exécution complète des tests unitaires et d'architecture Spring Modulith.

---

## 7. Enrichissement de la logique métier (sortir du simple « wrapper d'API »)

### Le problème
Au départ, l'application se contentait surtout de relayer et mettre en cache 3 recettes aléatoires issues de Spoonacular, avec peu de règles métier propres.

### La solution
Ajout de véritables règles métier dans le module `menu` :
- **Cycle de vie et verrouillage du menu** : Un menu du jour peut être régénéré tant qu'il est en brouillon, mais une fois validé par l'utilisateur, toute nouvelle régénération est bloquée (`409 Conflict`).
- **Créneaux alimentaires cohérents** : Structuration du menu en 3 créneaux réalistes (*Petit-déjeuner*, *Déjeuner*, *Dîner*) plutôt que 3 plats aléatoires, avec possibilité de régénérer un seul plat ciblé sans perdre les deux autres.


---

## 6. Erreur 404 au rafraîchissement d'une page sur Render

**Le problème :**  
Une fois déployé sur Render, naviguer normalement dans l'application fonctionnait bien, mais actualiser une page (F5) ou taper directement une route comme `/favoris` dans la barre d'adresse provoquait une erreur `404 Not Found` (sans aucune erreur côté backend).

**La solution :**  
Il ne s'agissait pas d'un problème de CORS ni du backend, mais du fonctionnement classique d'une SPA React : les routes comme `/favoris` n'existent que côté navigateur via React Router, alors que Render cherchait un fichier physique `/favoris` sur le serveur statique.  
L'ajout d'une règle **Rewrite** (`/*` → `/index.html`) dans l'onglet *Redirects/Rewrites* du Static Site sur Render permet de renvoyer `index.html` sur toutes les URLs et de laisser React Router afficher la bonne page.

---

## 7. Limiter les tentatives de connexion sans verrouillage abusif (US 19)

**Le problème :**  
Protéger `/api/auth/login` contre le brute-force en verrouillant directement le compte en base de données (`status = SUSPENDED`) aurait permis à un attaquant de bloquer volontairement n'importe quel utilisateur (y compris l'administrateur) simplement en envoyant 5 mauvais mots de passe.

**La solution :**  
Mise en place d'un limiteur en mémoire (`LoginRateLimiter` via Caffeine, sans modification de la base de données) qui suit les échecs sur une fenêtre glissante de 15 minutes par couple `(IP, identifiant)` (5 essais) et par `IP` (20 essais), en tenant compte de l'en-tête `X-Forwarded-For` derrière le proxy Render.  
En cas de dépassement, seule l'IP fautive reçoit une réponse `429 Too Many Requests` (`Retry-After`) affichée proprement sur la page de connexion, tandis que l'utilisateur légitime depuis une autre IP peut toujours se connecter et réinitialiser son compteur dès qu'il réussit.
