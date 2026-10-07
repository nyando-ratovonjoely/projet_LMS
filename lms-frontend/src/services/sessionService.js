import api from './api'

// Une fonction = une adresse de l'API Sessions

export async function createSession(data) {
  const response = await api.post('/sessions', data)
  return response.data   // l'id de la session créée
}