import api from './api'

// Pays, avec leurs identifiants fiscaux
export async function getCountries() {
  const response = await api.get('/countries')
  return response.data
}