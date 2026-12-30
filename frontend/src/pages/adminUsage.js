const toCount = (value) => (Number.isFinite(value) ? value : 0);

/** Convertit « 2026-12-23 » en « 23/12/2026 » sans passer par Date, qui décalerait le jour selon le fuseau. */
export const formatUsageDate = (isoDate) => {
  const [year, month, day] = (isoDate || '').split('-');
  return year && month && day ? `${day}/${month}/${year}` : '';
};

/** Prépare la consommation globale renvoyée par GET /admin/spoonacular-usage. */
export const summarizeUsage = (usage) => ({
  today: toCount(usage?.requestCountToday),
  withoutAccountToday: toCount(usage?.withoutAccountToday),
  total: toCount(usage?.requestCountTotal),
  dayLabel: [formatUsageDate(usage?.date), usage?.timeZone].filter(Boolean).join(' '),
});

/** Prépare la consommation d'un utilisateur renvoyé par GET /admin/users. */
export const summarizeUserUsage = (user) => ({
  today: toCount(user?.requestCountToday),
  total: toCount(user?.requestCount),
});

/** Cumul des appels sans compte (visiteurs et comptes supprimés) : cumul global moins cumul des comptes. */
export const countTotalWithoutAccount = (usage, users) => {
  const totalByAccounts = users.reduce((sum, user) => sum + toCount(user.requestCount), 0);
  return Math.max(0, toCount(usage?.requestCountTotal) - totalByAccounts);
};
