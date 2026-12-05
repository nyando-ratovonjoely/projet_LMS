import api from './api'

// Historique d'un élément, ex : getHistory('COMPANY', 3)
export async function getHistory(entity, id) {
  const response = await api.get(`/history/${entity}/${id}`)
  return response.data
}

// Historique simple (une ligne par action), ex : getTimeline('TRAINING', 5)
export async function getTimeline(entity, id) {
  const response = await api.get(`/history/${entity}/${id}/timeline`)
  return response.data
}