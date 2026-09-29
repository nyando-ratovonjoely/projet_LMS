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
export async function getCompetences() {
  const response = await api.get('/competences')
  return response.data
}