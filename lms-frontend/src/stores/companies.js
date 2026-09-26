import { defineStore } from 'pinia'
import { ref } from 'vue'
import { initialCompanies } from '../data/companies'

export const useCompaniesStore = defineStore('companies', () => {
  const companies = ref(initialCompanies.map(c => ({ ...c })))

  const getCompanyById = (id) => companies.value.find(c => c.id === Number(id))

  const saveCompany = (companyData) => {
    const index = companies.value.findIndex(c => c.id === companyData.id)
    if (index !== -1) {
      companies.value[index] = { ...companies.value[index], ...companyData }
    } else {
      companies.value.unshift(companyData)
    }
  }

  const deleteCompany = (companyId) => {
    companies.value = companies.value.filter(c => c.id !== companyId)
  }

  return { companies, getCompanyById, saveCompany, deleteCompany }
})
