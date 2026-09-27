import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '../services/api'

export const useCompaniesStore = defineStore('companies', () => {
  const companies = ref([])   // liste des entreprises
  const countries = ref([])   // pays, avec leurs identifiants fiscaux
  const loading = ref(false)  // true pendant le chargement de la liste

  // Charger la liste des entreprises
  const loadCompanies = async () => {
    loading.value = true
    try {
      const response = await api.get('/companies')
      companies.value = response.data
    } finally {
      loading.value = false
    }
  }

  // Charger les pays (une seule fois)
  const loadCountries = async () => {
    if (countries.value.length > 0) return
    const response = await api.get('/countries')
    countries.value = response.data
  }

  // Détail d'une entreprise (pour le formulaire de modification)
  const getCompany = async (id) => {
    const response = await api.get(`/companies/${id}`)
    return response.data
  }

  // Créer une entreprise
  const createCompany = async (data) => {
    const response = await api.post('/companies', data)
    return response.data
  }

  // Modifier une entreprise
  const updateCompany = async (id, data) => {
    const response = await api.put(`/companies/${id}`, data)
    return response.data
  }

  // Activer ou désactiver, puis recharger la liste
  const toggleActive = async (company) => {
    const action = company.active ? 'deactivate' : 'activate'
    await api.patch(`/companies/${company.id}/${action}`)
    await loadCompanies()
  }

  return {
    companies, countries, loading,
    loadCompanies, loadCountries, getCompany, createCompany, updateCompany, toggleActive
  }
})