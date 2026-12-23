import axios from 'axios';

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ||
  'http://localhost:8081/api';

const TOKEN_KEY = 'regimenu.token';
const ROLE_KEY = 'regimenu.role';

/**
 * Gestion du token utilisateur.
 */
export const getToken = () => {
  return localStorage.getItem(TOKEN_KEY);
};

export const saveToken = (token) => {
  localStorage.setItem(TOKEN_KEY, token);
};

export const saveRole = (role) => {
  localStorage.setItem(ROLE_KEY, role);
};

export const getRole = () => {
  return localStorage.getItem(ROLE_KEY);
};

export const clearToken = () => {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(ROLE_KEY);
};

/**
 * Ajout automatique du token JWT
 * dans les requêtes vers le backend.
 */
axios.interceptors.request.use((config) => {
  const token = getToken();

  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

/**
 * Gestion automatique des sessions expirées.
 *
 * Si une API protégée répond avec une erreur 401 :
 * - le token est supprimé ;
 * - une notification est envoyée au frontend ;
 * - l'utilisateur est redirigé vers la connexion.
 */
axios.interceptors.response.use(
  (response) => response,

  (error) => {
    const status = error.response?.status;
    const requestUrl = error.config?.url || '';

    // Les erreurs du login et de l'inscription
    // doivent rester affichées dans leurs formulaires.
    const isAuthRequest =
      requestUrl.includes('/auth/login') ||
      requestUrl.includes('/auth/register');

    if (
      status === 401 &&
      !isAuthRequest &&
      getToken()
    ) {
      // Suppression du token expiré.
      clearToken();

      // Notification globale affichée par App.jsx.
      window.dispatchEvent(
        new CustomEvent('regimenu:toast', {
          detail: {
            type: 'info',
            message:
              'Votre session a expiré. Veuillez vous reconnecter.',
          },
        }),
      );

      // Retour vers la page de connexion.
      window.location.href = '/login';
    }

    // L'erreur reste disponible pour le composant appelant.
    return Promise.reject(error);
  },
);

/**
 * =========================================================
 * AUTHENTIFICATION
 * =========================================================
 */

export const login = async (
  identifier,
  password,
) => {
  const response = await axios.post(
    `${API_BASE_URL}/auth/login`,
    {
      identifier,
      password,
    },
  );

  saveToken(response.data.token);
  saveRole(response.data.role);

  return response.data;
};

export const register = async (
  username,
  email,
  password,
) => {
  const response = await axios.post(
    `${API_BASE_URL}/auth/register`,
    {
      username,
      email,
      password,
    },
  );

  saveToken(response.data.token);
  saveRole(response.data.role);

  return response.data;
};

export const logout = () => {
  clearToken();
};

/**
 * =========================================================
 * MENUS
 * =========================================================
 */

/**
 * Récupère le menu du jour et son état de validation.
 */
export const getTodayMeals = async () => {
  try {
    const response = await axios.get(
      `${API_BASE_URL}/meals/today`,
    );

    return {
      meals: response.data.meals || [],
      validated: Boolean(response.data.validated),
      validatedAt: response.data.validatedAt || null,
    };
  } catch (error) {
    console.warn(
      'getTodayMeals : bascule sur getRandomMeals en secours',
      error,
    );

    const fallbackMeals = await getRandomMeals();
    return {
      meals: fallbackMeals,
      validated: false,
      validatedAt: null,
    };
  }
};

/**
 * Régénère les repas du jour (uniquement si non validé).
 */
export const regenerateMeals = async () => {
  const response = await axios.post(
    `${API_BASE_URL}/meals/regenerate`,
  );

  return {
    meals: response.data.meals || [],
    validated: Boolean(response.data.validated),
    validatedAt: response.data.validatedAt || null,
  };
};

/**
 * Régénère uniquement un créneau spécifique (BREAKFAST, LUNCH, DINNER).
 */
export const regenerateMealSlot = async (mealType) => {
  const response = await axios.post(
    `${API_BASE_URL}/meals/regenerate/${mealType}`,
  );

  return {
    meals: response.data.meals || [],
    validated: Boolean(response.data.validated),
    validatedAt: response.data.validatedAt || null,
  };
};

/**
 * Valide et verrouille le menu du jour pour l'utilisateur connecté (US 13 / v1.0).
 */
export const validateTodayMeals = async () => {
  const response = await axios.post(
    `${API_BASE_URL}/meals/today/validate`,
  );

  return {
    meals: response.data.meals || [],
    validated: Boolean(response.data.validated),
    validatedAt: response.data.validatedAt || null,
  };
};

/**
 * Historique des menus validés des jours précédents (US 14 / v1.0).
 * Renvoie [{ date, validatedAt, meals: [...] }], du plus récent au plus ancien.
 */
export const getMealsHistory = async () => {
  const response = await axios.get(
    `${API_BASE_URL}/meals/history`,
  );

  return response.data || [];
};

/**
 * =========================================================
 * RECETTES
 * =========================================================
 */

/**
 * Récupère des recettes aléatoires.
 */
export const getRandomMeals = async () => {
  try {
    const response = await axios.get(
      `${API_BASE_URL}/meals/random`,
    );

    return response.data.meals;
  } catch (error) {
    console.warn(
      'Mode secours Mock activé pour l’accueil.',
      error,
    );

    return [
      {
        id: 633166,
        title:
          'Soupe à l’avocat, au maïs, à la tomate et aux tortillas',
        imageUrl:
          'https://img.spoonacular.com/recipes/633166-556x370.jpg',
        readyInMinutes: 45,
        isVegetarian: false,
        isVegan: false,
      },

      {
        id: 655103,
        title: 'Crostata aux pêches',
        imageUrl:
          'https://img.spoonacular.com/recipes/655103-556x370.png',
        readyInMinutes: 45,
        isVegetarian: true,
        isVegan: false,
      },

      {
        id: 716426,
        title:
          'Riz sauté au chou-fleur, au riz complet et aux légumes',
        imageUrl:
          'https://img.spoonacular.com/recipes/716426-556x370.jpg',
        readyInMinutes: 30,
        isVegetarian: true,
        isVegan: true,
      },
    ];
  }
};

/**
 * Récupère les détails d'une recette.
 */
export const getRecipeDetails = async (id) => {
  const response = await axios.get(
    `${API_BASE_URL}/meals/${id}`,
  );

  return response.data;
};

/**
 * Alias conservé pour compatibilité.
 */
export const getMealDetails = getRecipeDetails;

/**
 * =========================================================
 * PROFIL
 * =========================================================
 */

/**
 * Récupère le profil de l'utilisateur connecté.
 */
export const getUserProfile = async () => {
  const response = await axios.get(
    `${API_BASE_URL}/profile`,
  );

  return response.data;
};

/**
 * Met à jour les préférences alimentaires.
 */
export const updateUserProfile = async (
  preferences,
) => {
  const response = await axios.put(
    `${API_BASE_URL}/profile`,
    preferences,
  );

  return response.data;
};

/**
 * =========================================================
 * ADMINISTRATION
 * =========================================================
 */

export const getAdminUsers = async () => {
  const response = await axios.get(
    `${API_BASE_URL}/admin/users`,
  );

  return response.data;
};

/**
 * Consommation Spoonacular globale : jour en cours (UTC) et cumul (US 17).
 */
export const getSpoonacularUsage = async () => {
  const response = await axios.get(
    `${API_BASE_URL}/admin/spoonacular-usage`,
  );

  return response.data;
};

export const suspendAdminUser = async (
  userId,
) => {
  const response = await axios.put(
    `${API_BASE_URL}/admin/users/${userId}/suspend`,
    null,
  );

  return response.data;
};

export const deleteAdminUser = async (
  userId,
) => {
  await axios.delete(
    `${API_BASE_URL}/admin/users/${userId}`,
  );
};

/**
 * =========================================================
 * FAVORIS
 * =========================================================
 */

export const getFavorites = async () => {
  const response = await axios.get(
    `${API_BASE_URL}/favorites`,
  );

  return response.data.map((favorite) => ({
    id: favorite.recipeId,
    title: favorite.title,
    imageUrl: favorite.image || '',
  }));
};

export const addFavorite = async (meal) => {
  await axios.post(
    `${API_BASE_URL}/favorites/${meal.id}`,
    {
      title: meal.title,
      image: meal.imageUrl || meal.image || '',
    },
  );
};

export const removeFavorite = async (
  recipeId,
) => {
  await axios.delete(
    `${API_BASE_URL}/favorites/${recipeId}`,
  );
};