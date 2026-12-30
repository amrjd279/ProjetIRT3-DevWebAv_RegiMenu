import { useState, useEffect } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import {
  getTodayMeals,
  regenerateMeals,
  regenerateMealSlot,
  validateTodayMeals,
  getUserProfile,
  getToken,
} from '../services/api';
import MealCard from '../components/MealCard';
import './Home.css';

export default function Home() {
  const navigate = useNavigate();
  const [meals, setMeals] = useState([]);
  const [isValidated, setIsValidated] = useState(false);
  const [validatedAt, setValidatedAt] = useState(null);
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [regeneratingSlot, setRegeneratingSlot] = useState(null);
  const [validating, setValidating] = useState(false);
  const [feedbackError, setFeedbackError] = useState(null);

  useEffect(() => {
    async function loadData() {
      try {
        let currentProfile = null;
        try {
          currentProfile = await getUserProfile();
          setProfile(currentProfile);
        } catch (err) {
          console.warn("Profil non récupéré (mode visiteur anonyme)", err);
        }

        const menuData = await getTodayMeals();
        setMeals(menuData.meals || []);
        setIsValidated(Boolean(menuData.validated));
        setValidatedAt(menuData.validatedAt || null);
        if (!menuData.meals || menuData.meals.length === 0) {
          setFeedbackError(
            "Aucune recette compatible n'a été trouvée avec vos préférences et allergies actuelles."
          );
        }
      } catch (err) {
        if (err.response?.status === 404) {
          setMeals([]);
          setFeedbackError(
            err.response?.data?.message ||
              "Aucune recette compatible n'a été trouvée avec vos préférences et allergies actuelles."
          );
        } else {
          console.error("Erreur chargement menu du jour", err);
          setFeedbackError("Impossible de charger le menu du jour pour le moment.");
        }
      } finally {
        setLoading(false);
      }
    }

    loadData();
  }, []);

  const handleRegenerate = async () => {
    if (isValidated) {
      window.alert("Ce menu a déjà été validé pour aujourd'hui et ne peut plus être modifié.");
      return;
    }

    setRefreshing(true);
    setFeedbackError(null);
    try {
      const result = await regenerateMeals();
      const nextMeals = result.meals || [];
      setMeals(nextMeals);
      setIsValidated(Boolean(result.validated));
      setValidatedAt(result.validatedAt || null);
      if (nextMeals.length === 0) {
        setFeedbackError(
          "Aucune recette compatible n'a été trouvée avec vos préférences et allergies actuelles."
        );
      }
    } catch (error) {
      if (error.response?.status === 404) {
        setFeedbackError(
          error.response?.data?.message ||
            "Aucune recette compatible n'a été trouvée avec vos préférences et allergies actuelles. Essayez d'assouplir certains critères dans votre profil."
        );
        return;
      }

      if (error.response?.status === 409) {
        window.alert("Le menu du jour a déjà été validé et ne peut plus être régénéré.");
        setIsValidated(true);
        return;
      }

      if (error.response?.status === 401) {
        window.alert(
          'Vous devez être connecté pour régénérer votre menu.'
        );
        navigate('/login');
        return;
      }

      console.error("Erreur lors de la régénération du menu", error);
      setFeedbackError("Impossible de régénérer le menu pour le moment.");
    } finally {
      setRefreshing(false);
    }
  };

  const handleRegenerateSlot = async (mealType) => {
    if (isValidated) {
      window.alert("Ce menu a déjà été validé pour aujourd'hui et ne peut plus être modifié.");
      return;
    }

    setRegeneratingSlot(mealType);
    setFeedbackError(null);
    try {
      const result = await regenerateMealSlot(mealType);
      setMeals(result.meals || []);
      setIsValidated(Boolean(result.validated));
      setValidatedAt(result.validatedAt || null);
    } catch (error) {
      if (error.response?.status === 404) {
        setFeedbackError(
          error.response?.data?.message ||
            "Aucune autre recette compatible n'a été trouvée pour ce créneau avec vos préférences actuelles."
        );
        return;
      }

      if (error.response?.status === 409) {
        window.alert("Le menu du jour a déjà été validé et ne peut plus être modifié.");
        setIsValidated(true);
        return;
      }

      if (error.response?.status === 401) {
        window.alert('Vous devez être connecté pour changer un plat.');
        navigate('/login');
        return;
      }

      console.error(`Erreur lors de la régénération du créneau ${mealType}`, error);
      setFeedbackError("Impossible de remplacer ce plat pour le moment.");
    } finally {
      setRegeneratingSlot(null);
    }
  };

  const getMealSlotLabel = (mealType, index) => {
    switch (mealType) {
      case 'BREAKFAST':
        return 'Petit-déjeuner';
      case 'LUNCH':
        return 'Déjeuner';
      case 'DINNER':
        return 'Dîner';
      default:
        return `Repas #${index + 1}`;
    }
  };

  const handleValidate = async () => {
    if (!profile && !getToken()) {
      window.alert('Vous devez être connecté pour valider votre menu du jour.');
      navigate('/login');
      return;
    }

    if (isValidated) {
      return;
    }

    setValidating(true);
    try {
      const result = await validateTodayMeals();
      setMeals(result.meals || []);
      setIsValidated(true);
      setValidatedAt(result.validatedAt || null);

      window.dispatchEvent(
        new CustomEvent('regimenu:toast', {
          detail: {
            type: 'success',
            message: 'Votre menu du jour a été validé avec succès !',
          },
        }),
      );
    } catch (error) {
      if (error.response?.status === 409) {
        window.alert("Le menu du jour a déjà été validé.");
        setIsValidated(true);
        return;
      }

      if (error.response?.status === 401) {
        window.alert('Vous devez être connecté pour valider votre menu.');
        navigate('/login');
        return;
      }

      console.error("Erreur lors de la validation du menu", error);
    } finally {
      setValidating(false);
    }
  };

  const getActiveBadges = () => {
    if (!profile) return [];
    const badges = [];
    if (profile.isVegetarian) badges.push({ label: 'Végétarien', icon: '🥗' });
    if (profile.isVegan) badges.push({ label: 'Végan', icon: '🌱' });
    if (profile.isGlutenFree) badges.push({ label: 'Sans gluten', icon: '🌾' });
    if (profile.isLactoseFree) badges.push({ label: 'Sans lactose', icon: '🥛' });
    if (profile.isAllergyPeanut) badges.push({ label: 'Sans arachides', icon: '🥜' });
    if (profile.isAllergyDairy) badges.push({ label: 'Allergie lait', icon: '🥛' });
    if (profile.isAllergyGluten) badges.push({ label: 'Allergie gluten', icon: '🌾' });
    if (profile.isAllergyEgg) badges.push({ label: 'Sans œufs', icon: '🥚' });
    if (profile.isAllergySeafood) badges.push({ label: 'Sans fruits de mer', icon: '🦐' });
    return badges;
  };

  const activeBadges = getActiveBadges();

  if (loading) {
    return (
      <div className="loader-container">
        <div className="spinner"></div>
        <p>Chargement des propositions du jour...</p>
      </div>
    );
  }

  return (
    <div className="home-container">
      <div className="home-header">
        <h1>Menu du Jour</h1>
        <p>
          {profile
            ? `Suggestions personnalisées pour ${profile.username || 'votre profil'}.`
            : "Vos suggestions de repas du jour. Cliquez sur une recette pour voir les détails :"}
        </p>

        {activeBadges.length > 0 && (
          <div className="active-preferences-container">
            <span className="preferences-label">Préférences actives :</span>
            <div className="preferences-badges">
              {activeBadges.map((badge, index) => (
                <span key={index} className="preference-badge">
                  {badge.icon} {badge.label}
                </span>
              ))}
            </div>
          </div>
        )}

        {isValidated && (
          <div className="validation-status-banner">
            <span className="validation-badge">✓ Menu validé pour aujourd'hui</span>
            <p className="validation-info">
              Ce menu a été validé{validatedAt ? ` à ${new Date(validatedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}` : ''}.
              Il est verrouillé et ne peut plus être modifié.
            </p>
          </div>
        )}

        {!isValidated ? (
          <div className="header-actions">
            <button
              type="button"
              className="btn btn-primary"
              onClick={handleValidate}
              disabled={validating || meals.length === 0}
              aria-busy={validating}
              title="Entériner votre choix du jour"
            >
              {validating ? (
                <>
                  <span className="btn-spinner" aria-hidden="true"></span>
                  Validation en cours...
                </>
              ) : (
                "Valider mon menu du jour"
              )}
            </button>

            <button
              type="button"
              className="btn btn-secondary"
              onClick={handleRegenerate}
              disabled={refreshing}
              aria-busy={refreshing}
              title="Générer d'autres suggestions"
            >
              {refreshing ? (
                <>
                  <span className="btn-spinner" aria-hidden="true"></span>
                  Génération en cours...
                </>
              ) : (
                "Proposer d'autres repas"
              )}
            </button>
          </div>
        ) : (
          <div className="header-actions">
            <Link to="/historique" className="btn btn-secondary">
              Consulter l'historique des repas
            </Link>
          </div>
        )}
      </div>

      {feedbackError && (
        <div className="menu-feedback-banner" role="alert">
          <p>{feedbackError}</p>
          {profile && (
            <Link to="/profil" className="btn btn-secondary btn-sm">
              Ajuster mes préférences
            </Link>
          )}
        </div>
      )}

      {meals.length === 0 ? (
        <div className="empty-meals-state">
          <h2>Aucun repas disponible</h2>
          <p>
            Aucune recette ne correspond à l'ensemble de vos préférences et allergies sélectionnées.
            Essayez d'en désactiver quelques-unes dans votre profil puis relancez la génération.
          </p>
          <div className="empty-meals-actions">
            {profile && (
              <Link to="/profil" className="btn btn-primary">
                Modifier mes préférences
              </Link>
            )}
            <button
              type="button"
              className="btn btn-secondary"
              onClick={handleRegenerate}
              disabled={refreshing}
            >
              {refreshing ? 'Génération en cours...' : 'Réessayer'}
            </button>
          </div>
        </div>
      ) : (
        <div className="meals-grid">
          {meals.map((meal, index) => (
            <div key={meal.id || index} className="proposition-card-wrapper">
              <div className="proposition-tag">{getMealSlotLabel(meal.mealType, index)}</div>
              <MealCard meal={meal} />
              {!isValidated && meal.mealType && (
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => handleRegenerateSlot(meal.mealType)}
                  disabled={regeneratingSlot === meal.mealType || refreshing}
                  aria-busy={regeneratingSlot === meal.mealType}
                  aria-label={`Changer ce plat : ${getMealSlotLabel(meal.mealType, index)}`}
                >
                  {regeneratingSlot === meal.mealType && (
                    <span className="btn-spinner" aria-hidden="true"></span>
                  )}
                  Changer ce plat
                </button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
