import { useEffect, useState } from 'react';
import {
  deleteAdminUser,
  getAdminUsers,
  getSpoonacularUsage,
  suspendAdminUser
} from '../services/api';
import { countTotalWithoutAccount, summarizeUsage, summarizeUserUsage } from './adminUsage';
import './Admin.css';

export default function Admin() {
  const [users, setUsers] = useState([]);
  const [usage, setUsage] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const loadUsers = async () => {
    setLoading(true);
    setError('');
    try {
      const [loadedUsers, loadedUsage] = await Promise.all([
        getAdminUsers(),
        getSpoonacularUsage()
      ]);
      setUsers(loadedUsers);
      setUsage(loadedUsage);
    } catch (requestError) {
      setError(
        requestError.response?.data?.detail ||
        requestError.response?.data?.message ||
        'Accès refusé ou serveur indisponible.'
      );
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadUsers();
  }, []);

  const suspend = async (userId) => {
    try {
      await suspendAdminUser(userId);
      await loadUsers();
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'La suspension a échoué.');
    }
  };

  const remove = async (userId) => {
    if (!window.confirm('Supprimer définitivement cet utilisateur ?')) return;

    try {
      await deleteAdminUser(userId);
      await loadUsers();
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'La suppression a échoué.');
    }
  };

  const globalUsage = summarizeUsage(usage);

  return (
    <section className="admin-page">
      <div className="admin-heading">
        <div>
          <p className="admin-eyebrow">Administration</p>
          <h1>Supervision des comptes</h1>
          <p>Suivez la consommation Spoonacular et intervenez sur les comptes abusifs.</p>
        </div>
        {usage && (
          <div className="admin-totals">
            <div className="admin-total">
              <strong>{globalUsage.today}</strong>
              <span>requêtes API aujourd’hui</span>
            </div>
            <div className="admin-total">
              <strong>{globalUsage.total}</strong>
              <span>requêtes API au total</span>
            </div>
          </div>
        )}
      </div>

      {usage && (
        <p className="admin-usage-note">
          Journée du {globalUsage.dayLabel}, remise à zéro à minuit UTC.
        </p>
      )}

      {error && <p className="admin-error" role="alert">{error}</p>}
      {loading ? (
        <p className="admin-empty">Chargement des utilisateurs...</p>
      ) : users.length === 0 ? (
        <p className="admin-empty">Aucun utilisateur à afficher.</p>
      ) : (
        <div className="admin-table-wrapper">
          <table className="admin-table">
            <thead>
              <tr>
                <th>Utilisateur</th>
                <th>Rôle</th>
                <th>État</th>
                <th>API aujourd’hui</th>
                <th>API cumul</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {users.map((user) => {
                const userUsage = summarizeUserUsage(user);
                return (
                  <tr key={user.id}>
                    <td>
                      <strong>{user.username}</strong>
                      <span>{user.email}</span>
                    </td>
                    <td>{user.role.replace('ROLE_', '')}</td>
                    <td><span className={`status status-${user.status.toLowerCase()}`}>{user.status}</span></td>
                    <td className="request-count">{userUsage.today}</td>
                    <td className="request-count">{userUsage.total}</td>
                    <td className="admin-actions">
                      <button
                        type="button"
                        className="suspend-button"
                        disabled={user.status === 'SUSPENDED'}
                        onClick={() => suspend(user.id)}
                      >
                        Suspendre
                      </button>
                      <button
                        type="button"
                        className="delete-button"
                        disabled={user.role === 'ROLE_ADMIN'}
                        onClick={() => remove(user.id)}
                      >
                        Supprimer
                      </button>
                    </td>
                  </tr>
                );
              })}
              {usage && (
                <tr>
                  <td>
                    <strong>Utilisateurs non connectés</strong>
                    <span>Visiteurs et comptes supprimés</span>
                  </td>
                  <td>—</td>
                  <td>—</td>
                  <td className="request-count">{globalUsage.withoutAccountToday}</td>
                  <td className="request-count">{countTotalWithoutAccount(usage, users)}</td>
                  <td>—</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}