import api from './api'

// Une fonction = une adresse de l'API Formateurs

export async function getTrainers() {
  const response = await api.get('/trainers')
  return response.data
}

export async function getTrainer(id) {
  const response = await api.get(`/trainers/${id}`)
  return response.data
}

export async function createExternalTrainer(data) {
  const response = await api.post('/trainers/external', data)
  return response.data
}

export async function updateExternalTrainer(id, data) {
  const response = await api.put(`/trainers/external/${id}`, data)
  return response.data
}

export async function activateTrainer(id) {
  await api.patch(`/trainers/${id}/activate`)
}

export async function deactivateTrainer(id) {
  await api.patch(`/trainers/${id}/deactivate`)
}