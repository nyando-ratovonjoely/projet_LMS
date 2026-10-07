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