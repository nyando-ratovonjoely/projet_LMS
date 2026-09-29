import api from './api'

// Une fonction = une adresse de l'API Formations

export async function createTraining(data) {
  const response = await api.post('/trainings', data)
  return response.data   // l'id de la formation créée
}