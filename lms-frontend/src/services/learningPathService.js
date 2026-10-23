import api from './api'

// Une fonction = une adresse de l'API Learning paths

export async function createLearningPath(data) {
  const response = await api.post('/learning-paths', data)
  return response.data   // l'id du parcours créé
}

export async function getLearningPaths() {
  const response = await api.get('/learning-paths')
  return response.data
}

export async function getLearningPath(id) {
  const response = await api.get(`/learning-paths/${id}`)
  return response.data
}

export async function publishLearningPath(id) {
  await api.patch(`/learning-paths/${id}/publish`)
}

export async function archiveLearningPath(id) {
  await api.patch(`/learning-paths/${id}/archive`)
}

export async function updateLearningPath(id, data) {
  await api.put(`/learning-paths/${id}`, data)
}