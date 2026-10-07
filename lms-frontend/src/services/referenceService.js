import api from './api'

// Pays, avec leurs identifiants fiscaux
export async function getCountries() {
  const response = await api.get('/countries')
  return response.data
}

// Toutes les listes de référence (types de formateur, catégories, niveaux…)
export async function getReferences() {
  const response = await api.get('/references')
  return response.data
}

// Liste des compétences
export async function getCompetencies() {
  const response = await api.get('/competencies')
  return response.data
}

// Salles de formation (avec leur pays et leur capacité)
export async function getRooms() {
  const response = await api.get('/rooms')
  return response.data
}