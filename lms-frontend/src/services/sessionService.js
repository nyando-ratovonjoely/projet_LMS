import api from './api'

// Une fonction = une adresse de l'API Sessions

export async function createSession(data) {
  const response = await api.post('/sessions', data)
  return response.data   // l'id de la session créée
}

export async function getSessions() {
  const response = await api.get('/sessions')
  return response.data
}

export async function getSession(id) {
  const response = await api.get(`/sessions/${id}`)
  return response.data
}

export async function updateSession(id, data) {
  await api.put(`/sessions/${id}`, data)
}

export async function cancelSession(id, reason) {
  await api.patch(`/sessions/${id}/cancel`, { reason })
}

export async function replanSession(id) {
  await api.patch(`/sessions/${id}/replan`)
}

// Fichier Excel des sessions à venir, reçu comme un fichier binaire (Blob)
export async function exportUpcomingSessions() {
  const response = await api.get('/sessions/export', { responseType: 'blob' })
  return response.data
}