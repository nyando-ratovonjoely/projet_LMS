<script setup>
import { ref, computed, onMounted } from 'vue'
import MainLayout from '../../layouts/MainLayout.vue'
import { useCompaniesStore } from '../../stores/companies'
import { countryFlagFor } from '../../data/countries'
import { getErrorMessage } from '../../services/api'
import HistoryTable from '../../components/history/HistoryTable.vue'

const companiesStore = useCompaniesStore()
const errorMessage = ref('')

// Filtres
const searchQuery = ref('')
const selectedCountry = ref('ALL')
const selectedStatus = ref('ACTIVE')

// Au chargement de la page : on récupère les entreprises et les countries depuis l'API
onMounted(async () => {
  try {
    await companiesStore.loadCompanies()
    await companiesStore.loadCountries()
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
})

// Liste des pays présents dans les données
const availableCountries = computed(() => {
  const set = new Set(companiesStore.companies.map(c => c.countryName).filter(Boolean))
  return Array.from(set).sort()
})

// Tous les pays de la base, pour le filtre (même ceux sans entreprise)
const countryOptions = computed(() => companiesStore.countries.map(c => c.name))

// KPI : total selon le statut choisi
const topTotalCount = computed(() => {
  if (selectedStatus.value === 'ALL') return companiesStore.companies.length
  const wantActive = selectedStatus.value === 'ACTIVE'
  return companiesStore.companies.filter(c => c.active === wantActive).length
})

const filteredCompanies = computed(() => {
  return companiesStore.companies.filter(c => {
    const query = searchQuery.value.toLowerCase().trim()
    const matchesSearch = !query ||
      c.name.toLowerCase().includes(query) ||
      c.email.toLowerCase().includes(query)

    const matchesCountry = selectedCountry.value === 'ALL' || c.countryName === selectedCountry.value

    const matchesStatus = selectedStatus.value === 'ALL' ||
      (selectedStatus.value === 'ACTIVE' && c.active) ||
      (selectedStatus.value === 'INACTIVE' && !c.active)

    return matchesSearch && matchesCountry && matchesStatus
  })
})

const resetFilters = () => {
  searchQuery.value = ''
  selectedCountry.value = 'ALL'
  selectedStatus.value = 'ACTIVE'
}

// Activer / désactiver une entreprise
const toggleStatus = async (company) => {
  errorMessage.value = ''
  try {
    await companiesStore.toggleActive(company)
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

// ----- Historique (fenêtre modale) -----

// Entreprise dont on affiche l'historique (null = fenêtre fermée)
const historyCompany = ref(null)

const openHistory = (company) => {
  historyCompany.value = company
}

const closeHistory = () => {
  historyCompany.value = null
}

// Noms lisibles des champs enregistrés par le backend
const historyLabels = computed(() => {
  const labels = {
    name: 'Company Name',
    email: 'Contact Email',
    phone: 'Phone',
    address: 'Address',
    countryId: 'Country',
    brief: 'Company Brief',
    active: 'Status'
  }
  // Identifiants fiscaux : taxId_1 → "NIF", taxId_2 → "STAT"…
  for (const country of companiesStore.countries) {
    for (const type of country.taxIdTypes) {
      labels['taxId_' + type.id] = type.code
    }
  }
  return labels
})

// Valeurs lisibles : id du pays → nom du pays, true/false → Active/Inactive
const formatHistoryValue = (field, value) => {
  if (field === 'countryId') {
    const country = companiesStore.countries.find(c => c.id === Number(value))
    return country ? country.name : value
  }
  if (field === 'active') {
    return value === 'true' ? 'Active' : 'Inactive'
  }
  return value
}
</script>

<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <!-- Top Bar -->
    <header class="h-28 bg-white border-b border-mist px-6 sm:px-12 flex items-center justify-between sticky top-0 z-10 shadow-xs">
      <div class="flex items-center gap-4">
        <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink hover:bg-cream">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>

        <div class="space-y-0.5">
          <h1 class="text-base sm:text-lg font-bold text-primary-dark uppercase tracking-wider leading-tight">
            Partner Companies
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/60">
            Manage external companies affiliated with your training providers
          </p>
        </div>
      </div>

      <RouterLink
        to="/companies/new"
        class="bg-primary hover:bg-primary-dark text-white px-4 py-2.5 rounded-lg text-xs font-semibold shadow-xs flex items-center gap-2 transition-all cursor-pointer"
      >
        <svg class="w-4 h-4 stroke-[2]" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
        <span class="hidden sm:inline">Add Company</span>
      </RouterLink>
    </header>

    <!-- Main Body -->
    <main class="p-6 sm:p-10 space-y-8 max-w-7xl w-full mx-auto">

      <!-- Message d'erreur -->
      <div v-if="errorMessage" class="bg-coral/10 border border-coral/30 text-coral text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>

      <!-- KPI Cards -->
      <div class="grid grid-cols-1 sm:grid-cols-2 gap-5">
        <div class="bg-white p-5 rounded-xl border border-mist shadow-xs flex items-center justify-between">
          <div>
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">
              {{ selectedStatus === 'ALL' ? 'Total Companies (All)' : 'Total Companies (Active)' }}
            </p>
            <p class="text-2xl font-extrabold text-primary-dark mt-1">{{ topTotalCount }}</p>
          </div>
          <div class="w-10 h-10 rounded-xl bg-primary-dark/10 text-primary-dark flex items-center justify-center font-bold text-xs">🏢</div>
        </div>

        <div class="bg-white p-5 rounded-xl border border-mist shadow-xs flex items-center justify-between">
          <div>
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Countries Represented</p>
            <p class="text-2xl font-extrabold text-primary mt-1">{{ availableCountries.length }}</p>
          </div>
          <div class="w-10 h-10 rounded-xl bg-primary/10 text-primary flex items-center justify-center font-bold text-xs">🌍</div>
        </div>
      </div>

      <!-- Filter & Search Toolbar -->
      <div class="bg-white p-4 rounded-xl shadow-xs border border-mist flex flex-col md:flex-row gap-3 items-stretch md:items-center justify-between">
        <div class="flex flex-col sm:flex-row gap-3 items-stretch sm:items-center flex-1">

          <div class="relative flex-1">
            <span class="absolute inset-y-0 left-0 flex items-center pl-3.5 pointer-events-none text-ink/40">
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"/></svg>
            </span>
            <input
              v-model="searchQuery"
              type="text"
              placeholder="Search by company name or email..."
              class="w-full pl-10 pr-4 py-2 border border-mist rounded-lg text-xs text-ink focus:outline-none focus:ring-2 focus:ring-primary focus:border-transparent transition-all placeholder:text-ink/40"
            />
          </div>

          <!-- Dynamic country filter: generated from data, never hardcoded -->
          <select v-model="selectedCountry" class="border border-mist rounded-lg px-3 py-2 text-xs text-ink bg-white focus:outline-none focus:ring-2 focus:ring-primary cursor-pointer">
            <option value="ALL">All Countries</option>
              <option v-for="country in countryOptions" :key="country" :value="country">{{ country }}</option>
          </select>

          <select v-model="selectedStatus" class="border border-mist rounded-lg px-3 py-2 text-xs text-ink bg-white focus:outline-none focus:ring-2 focus:ring-primary cursor-pointer font-semibold">
            <option value="ALL">All Statuses</option>
            <option value="ACTIVE">Active Only</option>
            <option value="INACTIVE">Inactive Only</option>
          </select>

          <button
            v-if="searchQuery || selectedCountry !== 'ALL' || selectedStatus !== 'ACTIVE'"
            @click="resetFilters"
            class="text-xs font-semibold text-coral hover:underline px-2 py-1 cursor-pointer"
          >
            Reset
          </button>
        </div>
      </div>

      <!-- Data Table -->
      <div class="bg-white rounded-xl shadow-xs border border-mist overflow-hidden">
        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse min-w-[750px]">
            <thead class="bg-cream border-b border-mist text-xs font-bold text-primary-dark uppercase tracking-wider">
              <tr>
                <th class="py-4 px-6">Company</th>
                <th class="py-4 px-6">Country</th>
                <th class="py-4 px-6">Contact Email</th>
                <th class="py-4 px-6">Phone</th>
                <th class="py-4 px-6 text-right">Actions</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-mist/60 text-sm">
              <tr v-for="company in filteredCompanies" :key="company.id" class="hover:bg-cream/50 transition-colors group">
                <td class="py-4 px-6">
                  <div class="flex items-center gap-3.5">
                    <div class="w-9 h-9 rounded-full bg-primary-dark/10 text-primary-dark font-bold flex items-center justify-center text-xs flex-shrink-0">
                      {{ company.name.charAt(0) }}
                    </div>
                    <div class="min-w-0">
                      <p class="font-semibold text-primary-dark truncate">{{ company.name }}</p>
                      <p v-if="company.address" class="text-xs text-ink/50 truncate">{{ company.address }}</p>
                    </div>
                  </div>
                </td>

                <td class="py-4 px-6">
                  <span class="inline-flex items-center gap-1.5 bg-cream text-primary-dark border border-mist px-2.5 py-1 rounded-md text-xs font-semibold">
                    {{ countryFlagFor(company.countryName) }} {{ company.countryName }}                  </span>
                </td>

                <td class="py-4 px-6 text-xs text-ink/70">{{ company.email }}</td>

                <td class="py-4 px-6 text-xs text-ink/70">{{ company.phone }}</td>

                <td class="py-4 px-6 text-right space-x-3">
                  <RouterLink :to="`/companies/${company.id}/edit`" class="text-primary font-semibold text-xs hover:underline cursor-pointer">
                    Edit
                  </RouterLink>
                  <button @click="openHistory(company)" class="text-ink/40 hover:text-primary-dark text-xs font-semibold transition-colors cursor-pointer">
                    History
                  </button>
                  <button @click="toggleStatus(company)" class="text-ink/40 hover:text-ink text-xs font-semibold transition-colors cursor-pointer">
                    {{ company.active ? 'Disable' : 'Enable' }}
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-if="companiesStore.loading" class="p-12 text-center text-ink/40 text-sm">
          Loading...
        </div>
        <div v-else-if="filteredCompanies.length === 0" class="p-12 text-center text-ink/40 text-sm">
          No company matches your filtering criteria.
        </div>

      </div>
      <!-- Fenêtre de l'historique -->
      <div v-if="historyCompany"
           class="fixed inset-0 z-50 bg-ink/40 flex items-center justify-center p-4"
           @click.self="closeHistory">
        <div class="bg-cream rounded-xl w-full max-w-4xl max-h-[85vh] overflow-y-auto shadow-lg">
          <div class="flex items-center justify-between px-6 py-4 border-b border-mist bg-white rounded-t-xl">
            <h2 class="text-sm font-bold text-primary-dark">History — {{ historyCompany.name }}</h2>
            <button @click="closeHistory" class="text-ink/50 hover:text-ink text-lg cursor-pointer">✕</button>
          </div>
          <div class="p-4">
            <HistoryTable
              entity="COMPANY"
              :entity-id="historyCompany.id"
              :labels="historyLabels"
              :format-value="formatHistoryValue"
            />
          </div>
        </div>
      </div>
    </main>
  </MainLayout>
</template>
