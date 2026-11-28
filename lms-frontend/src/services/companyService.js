import api from './api'

// Une fonction = une adresse de l'API Entreprises

export async function getCompanies() {
  const response = await api.get('/companies')
  return response.data
}

export async function getCompany(id) {
  const response = await api.get(`/companies/${id}`)
  return response.data
}

export async function createCompany(data) {
  const response = await api.post('/companies', data)
  return response.data
}

export async function updateCompany(id, data) {
  const response = await api.put(`/companies/${id}`, data)
  return response.data
}

export async function activateCompany(id) {
  await api.patch(`/companies/${id}/activate`)
}

// Conséquences de la désactivation (formateurs, formations, sessions) avant de confirmer
export async function getDeactivationImpact(id) {
  const response = await api.get(`/companies/${id}/deactivation-impact`)
  return response.data
}

export async function deactivateCompany(id) {
  await api.patch(`/companies/${id}/deactivate`)
}