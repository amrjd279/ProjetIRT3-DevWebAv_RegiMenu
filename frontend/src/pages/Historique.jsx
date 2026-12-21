import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import MealCard from '../components/MealCard';
import { getMealsHistory, getToken } from '../services/api';
import './SavedMeals.css';

/**
 * Formate une date ISO "2026-12-20" en "dimanche 20 décembre 2026".
 * Le "T00:00:00" force l'heure locale et évite un décalage d'un jour.
 */
const formatDate = (isoDate) =>
  new Date(`${isoDate}T00:00:00`).toLocaleDateString('fr-FR', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  });

/**
 * Page Historique (US 14 / v1.0) :
 * affiche les menus validés des jours précédents, enregistrés en base,
 * du plus récent au plus ancien.
 */
export default function Historique() {
  const isAuthenticated = Boolean(getToken());
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(isAuthenticated);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (!isAuthenticated) {
      return undefined;
    }

    let active = true;

    getMealsHistory()
      .then((data) => {
        if (active) setHistory(data);
      })
      .catch((err) => {
        console.error('Impossible de charger l’historique.', err);
        if (active) setError('Impossible de charger l’historique pour le moment.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [isAuthenticated]);

  if (!isAuthenticated) {
    return (
      <div className="saved-meals-page">
        <div className="saved-meals-header">
          <h1>Historique des menus</h1>
        </div>
        <div className="empty-state">
          <Link to="/login">Connectez-vous</Link> pour voir l’historique de vos menus validés.
        </div>
      </div>
    );
  }

  return (
    <div className="saved-meals-page">
      <div className="saved-meals-header">
        <h1>Historique des menus</h1>
        <p>Vos menus validés des jours précédents.</p>
      </div>

      {loading && <div className="empty-state">Chargement…</div>}

      {!loading && error && <div className="empty-state">{error}</div>}

      {!loading && !error && history.length === 0 && (
        <div className="empty-state">Aucun menu validé pour le moment.</div>
      )}

      {!loading && !error && history.map((menu) => (
        <section className="history-day" key={menu.date}>
          <h2>{formatDate(menu.date)}</h2>
          <div className="saved-meals-grid">
            {menu.meals.map((meal) => (
              <MealCard meal={meal} key={`${menu.date}-${meal.id}`} />
            ))}
          </div>
        </section>
      ))}
    </div>
  );
}