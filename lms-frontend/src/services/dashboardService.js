import api from './api'

// Tout le dashboard en un seul appel
export async function getDashboard() {
  const response = await api.get('/dashboard')
  return response.data
}