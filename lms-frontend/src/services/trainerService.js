import api from './api'

// Une fonction = une adresse de l'API Formateurs

export async function getTrainers() {
  const response = await api.get('/trainers')
  return response.data
}