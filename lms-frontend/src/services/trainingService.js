import api from './api'

// Une fonction = une adresse de l'API Formations

export async function createTraining(data) {
  const response = await api.post('/trainings', data)
  return response.data   // l'id de la formation créée
}

export async function getTrainings() {
  const response = await api.get('/trainings')
  return response.data
}

export async function publishTraining(id) {
  await api.patch(`/trainings/${id}/publish`)
}

export async function duplicateTraining(id) {
  const response = await api.post(`/trainings/${id}/duplicate`)
  return response.data   // id de la copie
}

export async function getTraining(id) {
  const response = await api.get(`/trainings/${id}`)
  return response.data
}

// Fiche PDF de la formation, reçue comme un fichier binaire (Blob)
export async function exportTrainingPdf(id) {
  const response = await api.get(`/trainings/${id}/export/pdf`, { responseType: 'blob' })
  return response.data
}

export async function updateTraining(id, data) {
  await api.put(`/trainings/${id}`, data)
}

export async function assignTrainer(trainingId, trainerId) {
  await api.post(`/trainings/${trainingId}/trainers/${trainerId}`)
}

export async function unassignTrainer(trainingId, trainerId) {
  await api.delete(`/trainings/${trainingId}/trainers/${trainerId}`)
}

export async function archiveTraining(id) {
  await api.patch(`/trainings/${id}/archive`)
}