import api from './api'

// Journal d'activité : une page, avec les filtres (tous facultatifs).
// filters = { admin, entityType, action, from, to, search, page, size }
// Les filtres vides ne sont pas envoyés ; sans période, le backend prend les 7 derniers jours.
export async function getActivityLog(filters) {
  const params = {}
  for (const key in filters) {
    if (filters[key] !== '' && filters[key] !== null && filters[key] !== undefined) {
      params[key] = filters[key]
    }
  }
  const response = await api.get('/activity-log', { params })
  return response.data
}
