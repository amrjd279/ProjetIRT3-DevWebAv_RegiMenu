import { useEffect, useState } from 'react';
import MealCard from '../components/MealCard';
import { getFavorites } from '../services/api';
import './SavedMeals.css';

export default function Favoris() {
  const [favorites, setFavorites] = useState([]);

  useEffect(() => {
    getFavorites()
      .then(setFavorites)
      .catch((error) => {
        console.error('Impossible de charger les favoris.', error);
      });
  }, []);

  const handleFavoriteChange = (id, favorite) => {
    if (!favorite) {
      setFavorites((current) => current.filter((meal) => String(meal.id) !== String(id)));
    }
  };

  return (
    <div className="saved-meals-page">
      <div className="saved-meals-header">
        <h1>Mes recettes favorites</h1>
        <p>Retrouve ici les recettes que tu souhaites garder sous la main.</p>
      </div>
      {favorites.length === 0 ? (
        <div className="empty-state">Aucune recette favorite pour le moment.</div>
      ) : (
        <div className="saved-meals-grid">
          {favorites.map((meal) => (
            <MealCard
              key={meal.id}
              meal={meal}
              initialFavorite
              onFavoriteChange={handleFavoriteChange}
            />
          ))}
        </div>
      )}
    </div>
  );
}