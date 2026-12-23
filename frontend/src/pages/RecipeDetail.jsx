import { useEffect, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import {
  addFavorite,
  getFavorites,
  getRecipeDetails,
  getToken,
  removeFavorite,
} from '../services/api';
import { parseInstructions } from './recipeInstructions';
import './RecipeDetail.css';

export default function RecipeDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const [recipe, setRecipe] = useState(null);
  const [loadError, setLoadError] = useState('');
  const [loading, setLoading] = useState(true);
  const [favorite, setFavorite] = useState(false);
  const [savingFavorite, setSavingFavorite] = useState(false);

  useEffect(() => {
    getRecipeDetails(id)
      .then((data) => {
        setRecipe(data);
        setLoading(false);
      })
      .catch((error) => {
        const status = error.response?.status;
        const apiMessage = error.response?.data?.message;
        if (status === 429) {
          setLoadError(apiMessage || 'Le quota de l’API recettes est épuisé. Réessayez plus tard ou configurez une autre clé API.');
        } else if (status === 503) {
          setLoadError(apiMessage || 'L’API recettes est indisponible ou sa clé est invalide. Vérifiez sa configuration.');
        } else {
          setLoadError(apiMessage || 'Impossible de charger les détails de cette recette.');
        }
        setLoading(false);
      });

    if (getToken()) {
      getFavorites()
        .then((favorites) => {
          setFavorite(favorites.some((item) => String(item.id) === String(id)));
        })
        .catch((error) => {
          console.error('Impossible de charger les favoris.', error);
        });
    }
  }, [id]);

  const handleFavorite = async () => {
    if (!recipe || savingFavorite) return;

    setSavingFavorite(true);
    try {
      if (favorite) {
        await removeFavorite(recipe.id);
      } else {
        await addFavorite(recipe);
      }
      setFavorite((current) => !current);
    } catch (error) {
      console.error('Impossible de modifier le favori.', error);
    } finally {
      setSavingFavorite(false);
    }
  };

  // Retour à la page d'origine (accueil, favoris, historique...).
  // La clé "default" signifie que la recette a été ouverte directement par son URL :
  // il n'y a pas de page précédente dans l'application, on va donc à l'accueil.
  const handleBack = () => {
    if (location.key === 'default') {
      navigate('/');
    } else {
      navigate(-1);
    }
  };

  if (loading) {
    return (
      <div className="loader-container">
        <div className="spinner"></div>
        <p>Chargement des détails de la recette...</p>
      </div>
    );
  }

  if (!recipe) {
    return (
      <div className="loader-container recipe-load-error">
        <h2>Impossible d’afficher cette recette</h2>
        <p role="alert">{loadError || 'Cette recette est introuvable ou temporairement indisponible.'}</p>
        <button className="back-btn" onClick={handleBack}>← Retour</button>
      </div>
    );
  }

  return (
    <div className="recipe-detail-container">
      <button className="back-btn" onClick={handleBack}>
        ← Retour
      </button>

      <div className="recipe-header">
        <img src={recipe.imageUrl} alt={recipe.title} className="recipe-detail-image" />
        <div className="recipe-header-info">
          <h1>{recipe.title}</h1>
          <div className="recipe-meta-badges">
            <span className="meta-tag">⏱️ {recipe.readyInMinutes} min</span>
            {recipe.servings && <span className="meta-tag">👥 {recipe.servings} portions</span>}
            {recipe.isGlutenFree && <span className="badge gluten-free">Sans Gluten</span>}
            {recipe.isLactoseFree && <span className="badge lactose-free">Sans Lactose</span>}
            {recipe.isVegetarian && <span className="badge veggie">Végétarien</span>}
            {recipe.isVegan && <span className="badge vegan">Végan</span>}
          </div>
          <button
            type="button"
            className={`favorite-button ${favorite ? 'is-favorite' : ''}`}
            onClick={handleFavorite}
            disabled={savingFavorite}
          >
            {favorite ? '♥ Retirer des favoris' : '♡ Ajouter aux favoris'}
          </button>
        </div>
      </div>

      <div className="recipe-content-grid">
        <section className="ingredients-section">
          <h2>Ingrédients</h2>
          <ul>
            {recipe.extendedIngredients?.map((ing, idx) => (
              <li key={ing.id || idx}>{ing.original}</li>
            ))}
          </ul>
        </section>

        <section className="instructions-section">
          <h2>Instructions de préparation</h2>
          <div className="instructions-text">
            {recipe.instructions ? (
              <ol>
                {parseInstructions(recipe.instructions).map((step, idx) => (
                  <li key={`${step}-${idx}`}>{step}</li>
                ))}
              </ol>
            ) : (
              <p>Aucune instruction détaillée disponible.</p>
            )}
          </div>
        </section>
      </div>
    </div>
  );
}