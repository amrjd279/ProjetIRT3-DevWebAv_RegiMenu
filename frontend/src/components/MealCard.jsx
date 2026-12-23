import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { addFavorite, getFavorites, removeFavorite } from '../services/api';
import './MealCard.css';

export default function MealCard({
  meal,
  onFavoriteChange,
  initialFavorite = false,
}) {
  const [favorite, setFavorite] = useState(initialFavorite);
  const [savingFavorite, setSavingFavorite] = useState(false);

  useEffect(() => {
    let active = true;
    getFavorites()
      .then((favorites) => {
        if (active) {
          setFavorite(favorites.some((item) => String(item.id) === String(meal.id)));
        }
      })
      .catch((error) => {
        console.error('Impossible de charger les favoris.', error);
      });

    return () => {
      active = false;
    };
  }, [meal.id]);

  const handleFavorite = async () => {
    if (savingFavorite) return;

    setSavingFavorite(true);
    try {
      if (favorite) {
        await removeFavorite(meal.id);
      } else {
        await addFavorite(meal);
      }
      const nextFavorite = !favorite;
      setFavorite(nextFavorite);
      onFavoriteChange?.(meal.id, nextFavorite);
    } catch (error) {
      console.error('Impossible de modifier le favori.', error);
    } finally {
      setSavingFavorite(false);
    }
  };

  const favoriteLabel = favorite ? 'Retirer des favoris' : 'Ajouter aux favoris';

  return (
    <article className="meal-card">
      <div className="image-container">
        {/* Image décorative : le titre de la recette est juste en dessous */}
        {meal.imageUrl && (
          <img src={meal.imageUrl} alt="" className="meal-image" />
        )}
      </div>
      <div className="meal-info">
        <h3>
          <Link to={`/recipe/${meal.id}`} className="meal-link">
            {meal.title}
          </Link>
        </h3>
        {/* L'API des favoris ne renvoie pas la durée */}
        {meal.readyInMinutes > 0 && (
          <p className="meal-time">
            <span aria-hidden="true">⏱️</span> {meal.readyInMinutes} min
          </p>
        )}
        {(meal.isVegetarian || meal.isVegan) && (
          <div className="badges">
            {meal.isVegetarian && (
              <span className="badge veggie">
                <span aria-hidden="true">🌱</span> Végétarien
              </span>
            )}
            {meal.isVegan && (
              <span className="badge vegan">
                <span aria-hidden="true">🌿</span> Végan
              </span>
            )}
          </div>
        )}
        <button
          type="button"
          className={`favorite-button ${favorite ? 'is-favorite' : ''}`}
          onClick={handleFavorite}
          disabled={savingFavorite}
          aria-busy={savingFavorite}
          aria-label={`${favoriteLabel} : ${meal.title}`}
        >
          {savingFavorite ? (
            <span className="btn-spinner" aria-hidden="true"></span>
          ) : (
            <span aria-hidden="true">{favorite ? '♥' : '♡'}</span>
          )}
          {favoriteLabel}
        </button>
      </div>
    </article>
  );
}
