<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import MainLayout from '../../layouts/MainLayout.vue'
import { showToast } from '../../components/Toast.vue'
import Pagination from '../../components/Pagination.vue'
import HistoryTable from '../../components/history/HistoryTable.vue'
import HistoryTimeline from '../../components/history/HistoryTimeline.vue'
import { getErrorMessage } from '../../services/api'
import { getCompanies, activateCompany, deactivateCompany, getDeactivationImpact } from '../../services/companyService'
import { getCountries } from '../../services/referenceService'

// ----- Données de la page -----
const companies = ref([])     // entreprises venant de l'API
const countries = ref([])     // pays venant de l'API
const loading = ref(true)
const errorMessage = ref('')

// Au chargement de la page : on récupère les entreprises et les pays
onMounted(async () => {
  try {
    companies.value = await getCompanies()
    countries.value = await getCountries()
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
})

// ----- Filtres -----
const searchQuery = ref('')
const selectedCountry = ref('ALL')
const selectedStatus = ref('ACTIVE')

// Tous les pays de la base, pour le filtre
const countryOptions = computed(() => countries.value.map(c => c.name))

// Code du pays d'une entreprise (MG, MU…), pris dans les pays venant de la base
const countryCode = (countryId) => {
  const country = countries.value.find(c => c.id === countryId)
  return country ? country.abbreviation : ''
}

// Pays qui ont au moins une entreprise, pour le KPI
const representedCountries = computed(() => {
  const set = new Set(companies.value.map(c => c.countryName))
  return Array.from(set)
})

// KPI : total selon le statut choisi
const topTotalCount = computed(() => {
  if (selectedStatus.value === 'ALL') return companies.value.length
  const wantActive = selectedStatus.value === 'ACTIVE'
  return companies.value.filter(c => c.active === wantActive).length
})

// Entreprises affichées après les filtres
const filteredCompanies = computed(() => {
  return companies.value.filter(c => {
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

// ----- Activer / désactiver -----
// Disable : on affiche d'abord les conséquences (fenêtre d'alerte) ; Enable : réactivation directe
const toggleStatus = async (company) => {
  errorMessage.value = ''
  if (company.active) {
    await openDeactivation(company)
    return
  }
  try {
    await activateCompany(company.id)
    companies.value = await getCompanies()   // on recharge la liste
    showToast('Company reactivated.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

// ----- Désactivation (fenêtre d'alerte) -----
const deactivationCompany = ref(null)   // null = fenêtre fermée
const deactivationImpact = ref(null)    // { blocked, trainers: [...] } venant de l'API
const deactivationError = ref('')
const deactivating = ref(false)

const openDeactivation = async (company) => {
  try {
    deactivationImpact.value = await getDeactivationImpact(company.id)
    deactivationError.value = ''
    deactivationCompany.value = company
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

const closeDeactivation = () => {
  deactivationCompany.value = null
  deactivationImpact.value = null
}

// "Deactivate all" : le backend revérifie le blocage et désactive l'entreprise et ses formateurs
const confirmDeactivation = async () => {
  deactivationError.value = ''
  deactivating.value = true
  try {
    await deactivateCompany(deactivationCompany.value.id)
    closeDeactivation()
    companies.value = await getCompanies()   // on recharge la liste
    showToast('Company deactivated.')
  } catch (error) {
    deactivationError.value = getErrorMessage(error)
  } finally {
    deactivating.value = false
  }
}

// Date de l'API ("2027-01-05") → "05/01/2027"
const formatDay = (date) => date.split('-').reverse().join('/')

// ----- Historique (fenêtre modale) -----
const historyCompany = ref(null)   // null = fenêtre fermée

const openHistory = (company) => {
  historyCompany.value = company
}

const closeHistory = () => {
  historyCompany.value = null
}

// Noms lisibles des champs de l'historique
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
  for (const country of countries.value) {
    for (const type of country.taxIdTypes) {
      labels['taxId_' + type.id] = type.code   // taxId_1 → "NIF"
    }
  }
  return labels
})

// Valeurs lisibles : id du pays → nom, true/false → Active/Inactive
const formatHistoryValue = (field, value) => {
  if (field === 'countryId') {
    const country = countries.value.find(c => c.id === Number(value))
    return country ? country.name : value
  }
  if (field === 'active') {
    return value === 'true' ? 'Active' : 'Inactive'
  }
  return value
}
// ----- Pagination (dans le navigateur : on découpe la liste filtrée) -----
const PAGE_SIZE = 10
const currentPage = ref(1)

// Lignes de la page courante (les KPI et l'export utilisent toujours toute la liste filtrée)
const pagedCompanies = computed(() =>
  filteredCompanies.value.slice((currentPage.value - 1) * PAGE_SIZE, currentPage.value * PAGE_SIZE)
)

// Nouvelle recherche ou nouveau filtre (y compris Reset) → retour à la page 1
watch([searchQuery, selectedCountry, selectedStatus], () => {
  currentPage.value = 1
})

// La liste a rétréci (désactivation, archivage…) → dernière page qui existe encore
watch(() => filteredCompanies.value.length, (length) => {
  const lastPage = Math.max(1, Math.ceil(length / PAGE_SIZE))
  if (currentPage.value > lastPage) currentPage.value = lastPage
})
</script>

<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <!-- Top Bar -->
    <header class="bg-white border-b border-mist sticky top-0 z-10 shadow-xs">
      <div class="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 min-h-[7rem] py-4 flex flex-wrap items-center justify-between gap-x-4 gap-y-3">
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
      </div>
    </header>

    <!-- Main Body -->
    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-8">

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
          <div class="w-10 h-10 rounded-xl bg-primary-dark/10 text-primary-dark flex items-center justify-center font-bold text-xs"><svg class="w-5 h-5 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 21h18M5 21V7l8-4v18M19 21V11l-6-4m-4 6h.01M9 16h.01M9 12h.01"/></svg></div>
        </div>

        <div class="bg-white p-5 rounded-xl border border-mist shadow-xs flex items-center justify-between">
          <div>
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Countries Represented</p>
            <p class="text-2xl font-extrabold text-primary mt-1">{{ representedCountries.length }}</p>
          </div>
          <div class="w-10 h-10 rounded-xl bg-primary/10 text-primary flex items-center justify-center font-bold text-xs"><svg class="w-5 h-5 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3.055 11H5a2 2 0 012 2v1a2 2 0 002 2 2 2 0 012 2v2.945M8 3.935V5.5A2.5 2.5 0 0010.5 8h.5a2 2 0 012 2 2 2 0 104 0 2 2 0 012-2h1.064M15 20.488V18a2 2 0 012-2h3.064M21 12a9 9 0 11-18 0 9 9 0 0118 0z"/></svg></div>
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
              <tr v-for="company in pagedCompanies" :key="company.id" class="hover:bg-cream/50 transition-colors group">
                <td class="py-4 px-6">
                  <div class="flex items-center gap-3.5">
                    <div class="w-9 h-9 rounded-full bg-primary-dark/10 text-primary-dark font-bold flex items-center justify-center text-xs flex-shrink-0">
                      {{ company.name.charAt(0) }}
                    </div>
                    <div class="min-w-0">
                      <p class="font-semibold text-primary-dark truncate" :title="company.name">{{ company.name }}</p>
                      <p v-if="company.address" class="text-xs text-ink/50 truncate" :title="company.address">{{ company.address }}</p>
                    </div>
                  </div>
                </td>

                <td class="py-4 px-6">
                  <span class="inline-flex items-center gap-1.5 bg-cream text-primary-dark border border-mist px-2.5 py-1 rounded-md text-xs font-semibold">
                  <span class="font-bold text-ink/50">{{ countryCode(company.countryId) }}</span> {{ company.countryName }}
                  </span>
                </td>

                <td class="py-4 px-6 text-xs text-ink/70">{{ company.email }}</td>

                <td class="py-4 px-6 text-xs text-ink/70">{{ company.phone }}</td>

                <td class="py-4 px-6 text-right whitespace-nowrap">
                  <div class="inline-flex items-center justify-end gap-1">
                  <button @click="openHistory(company)" class="text-ink/40 hover:text-primary-dark p-1 transition-colors cursor-pointer" title="History" aria-label="History">
                    <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
                  </button>
                  <RouterLink :to="`/companies/${company.id}/edit`" title="Edit" aria-label="Edit" class="text-primary hover:text-primary-dark p-1 transition-colors cursor-pointer">
                    <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z"/></svg>
                  </RouterLink>
                  <button @click="toggleStatus(company)"
                    :title="company.active ? 'Disable' : 'Enable'" :aria-label="company.active ? 'Disable' : 'Enable'"
                    :class="company.active ? 'text-coral/80 hover:text-coral' : 'text-ink/40 hover:text-primary'"
                    class="p-1 transition-colors cursor-pointer">
                    <svg v-if="company.active" class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M18.364 18.364A9 9 0 005.636 5.636m12.728 12.728A9 9 0 015.636 5.636m12.728 12.728L5.636 5.636"/></svg>
                    <svg v-else class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
                  </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-if="loading" class="p-12 text-center text-ink/40 text-sm">
          Loading...
        </div>
        <div v-else-if="filteredCompanies.length === 0" class="p-12 text-center text-ink/40 text-sm">
          No company matches your filtering criteria.
        </div>

      </div>

      <!-- Pagination de la liste filtrée -->
      <Pagination v-model:page="currentPage" :page-size="PAGE_SIZE" :total="filteredCompanies.length" />
      <!-- Fenêtre de l'historique -->
      <div v-if="historyCompany"
           class="fixed inset-0 z-50 bg-ink/40 flex items-center justify-center p-4"
           @click.self="closeHistory">
        <div class="bg-cream rounded-xl w-full max-w-4xl max-h-[85vh] overflow-y-auto shadow-lg">
          <div class="flex items-center justify-between px-6 py-4 border-b border-mist bg-white rounded-t-xl">
            <h2 class="text-sm font-bold text-primary-dark">History — {{ historyCompany.name }}</h2>
            <button @click="closeHistory" class="text-ink/50 hover:text-ink text-lg cursor-pointer">✕</button>
          </div>
          <div class="p-4 space-y-4">
            <!-- Changements de statut (désactivation / réactivation), au-dessus du tableau du contenu -->
            <HistoryTimeline status-only entity="COMPANY" :entity-id="historyCompany.id" />
            <HistoryTable
              entity="COMPANY"
              :entity-id="historyCompany.id"
              :labels="historyLabels"
              :format-value="formatHistoryValue"
            />
          </div>
        </div>
      </div>

      <!-- Fenêtre d'alerte avant la désactivation (même cadre que la fenêtre de l'historique) -->
      <div v-if="deactivationCompany && deactivationImpact"
           class="fixed inset-0 z-50 bg-ink/40 flex items-center justify-center p-4"
           @click.self="closeDeactivation">
        <div class="bg-cream rounded-xl w-full max-w-md max-h-[85vh] overflow-y-auto shadow-lg">
          <div class="flex items-center justify-between px-6 py-4 border-b border-mist bg-white rounded-t-xl">
            <h2 class="text-sm font-bold truncate" :class="deactivationImpact.blocked ? 'text-coral' : 'text-primary-dark'">
              {{ deactivationImpact.blocked ? 'This company cannot be deactivated' : 'Deactivate this company?' }}
            </h2>
            <button @click="closeDeactivation" class="text-ink/50 hover:text-ink text-lg cursor-pointer">✕</button>
          </div>

          <div class="p-6 space-y-3">
            <!-- Explication courte -->
            <p class="text-xs text-ink/70">
              <template v-if="deactivationImpact.blocked">Replace these trainers on the highlighted sessions first.</template>
              <template v-else-if="deactivationImpact.trainers.length">These trainers will be deactivated and removed from their trainings and upcoming sessions.</template>
              <template v-else>This company has no active trainer.</template>
            </p>

            <!-- Une ligne par formateur -->
            <ul v-if="deactivationImpact.trainers.length" class="bg-white border border-mist rounded-lg divide-y divide-mist">
              <li v-for="trainer in deactivationImpact.trainers" :key="trainer.id"
                  class="px-3 py-2 text-xs flex items-center justify-between gap-3">
                <span class="font-semibold text-primary-dark truncate" :title="trainer.fullName">{{ trainer.fullName }}</span>
                <!-- Bloqué : ses sessions bloquantes (formation + date) ; sinon : nombre de formations et de sessions -->
                <span v-if="deactivationImpact.blocked" class="text-coral font-semibold truncate"
                      :title="trainer.sessions.filter(s => s.blocking).map(s => `${s.trainingTitle} (${formatDay(s.startDate)})`).join(', ')">
                  {{ trainer.sessions.filter(s => s.blocking).map(s => `${s.trainingTitle} (${formatDay(s.startDate)})`).join(', ') || '—' }}
                </span>
                <span v-else class="text-ink/50 whitespace-nowrap">
                  {{ trainer.trainingTitles.length }} {{ trainer.trainingTitles.length === 1 ? 'training' : 'trainings' }}
                  · {{ trainer.sessions.length }} {{ trainer.sessions.length === 1 ? 'session' : 'sessions' }}
                </span>
              </li>
            </ul>

            <!-- Erreur renvoyée par le backend (ex : une session est devenue bloquante entre-temps) -->
            <p v-if="deactivationError" class="text-xs text-coral font-semibold">{{ deactivationError }}</p>

            <div class="flex justify-end gap-2 pt-2">
              <button @click="closeDeactivation"
                class="px-4 py-2 rounded-lg text-xs font-semibold border border-mist bg-white text-ink/70 hover:bg-cream transition-colors cursor-pointer">
                Cancel
              </button>
              <button v-if="!deactivationImpact.blocked" @click="confirmDeactivation" :disabled="deactivating"
                class="px-4 py-2 rounded-lg text-xs font-semibold bg-coral text-white hover:opacity-90 transition-opacity cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed">
                {{ deactivating ? 'Deactivating...' : 'Deactivate all' }}
              </button>
            </div>
          </div>
        </div>
      </div>
    </main>
  </MainLayout>
</template>
