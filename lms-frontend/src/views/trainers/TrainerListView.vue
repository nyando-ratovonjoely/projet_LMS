<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import MainLayout from '../../layouts/MainLayout.vue'
import { showToast } from '../../components/Toast.vue'
import Pagination from '../../components/Pagination.vue'
import HistoryTable from '../../components/history/HistoryTable.vue'
import HistoryTimeline from '../../components/history/HistoryTimeline.vue'
import { getErrorMessage } from '../../services/api'
import { getTrainers, activateTrainer, deactivateTrainer, exportTrainers, syncTrainersWithSalesforce } from '../../services/trainerService'
import { getCountries, getReferences } from '../../services/referenceService'
import { getCompanies } from '../../services/companyService'

// ----- Données de la page -----
const trainers = ref([])       // formateurs venant de l'API
const countries = ref([])      // pays venant de l'API
const trainerTypes = ref([])   // types de formateur venant de l'API (Internal, External)
const loading = ref(true)
const errorMessage = ref('')
const companies = ref([])      // entreprises venant de l'API (pour l'historique)

// Au chargement : formateurs, pays et types de formateur
onMounted(async () => {
  try {
    trainers.value = await getTrainers()
    countries.value = await getCountries()
    companies.value = await getCompanies()
    const references = await getReferences()
    trainerTypes.value = references.trainerTypes
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
})

// ----- Filtres -----
const searchQuery = ref('')
const selectedTypeCode = ref('ALL')
const selectedCountryCode = ref('ALL')
const selectedStatus = ref('ACTIVE')

// Formateurs affichés après les filtres
const filteredTrainers = computed(() => {
  return trainers.value.filter(t => {
    const query = searchQuery.value.toLowerCase().trim()
    const matchesSearch = !query ||
      `${t.firstName} ${t.lastName}`.toLowerCase().includes(query) ||
      t.email.toLowerCase().includes(query) ||
      (t.companyName && t.companyName.toLowerCase().includes(query)) ||
      t.specialty.toLowerCase().includes(query)

    const matchesType = selectedTypeCode.value === 'ALL' || t.trainerTypeCode === selectedTypeCode.value
    const matchesCountry = selectedCountryCode.value === 'ALL' || t.countryCode === selectedCountryCode.value

    const matchesStatus = selectedStatus.value === 'ALL' ||
      (selectedStatus.value === 'ACTIVE' && t.active) ||
      (selectedStatus.value === 'INACTIVE' && !t.active)

    return matchesSearch && matchesType && matchesCountry && matchesStatus
  })
})

// KPI
const internalCount = computed(() => filteredTrainers.value.filter(t => t.trainerTypeCode === 'INTERNAL').length)
const externalCount = computed(() => filteredTrainers.value.filter(t => t.trainerTypeCode === 'EXTERNAL').length)

const resetFilters = () => {
  searchQuery.value = ''
  selectedTypeCode.value = 'ALL'
  selectedCountryCode.value = 'ALL'
  selectedStatus.value = 'ACTIVE'
}

// ----- Activer / désactiver -----
const toggleStatus = async (trainer) => {
  errorMessage.value = ''
  try {
    if (trainer.active) {
      await deactivateTrainer(trainer.id)
    } else {
      await activateTrainer(trainer.id)
    }
    trainers.value = await getTrainers()   // on recharge la liste
    showToast(trainer.active ? 'Trainer deactivated.' : 'Trainer reactivated.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

// ----- Fiche du formateur (clic sur la ligne) -----
const router = useRouter()

const openProfile = (trainer) => {
  router.push(`/trainers/${trainer.id}`)
}

// ----- Historique (fenêtre modale) -----
const historyTrainer = ref(null)   // null = fenêtre fermée

const openHistory = (trainer) => {
  historyTrainer.value = trainer
}

const closeHistory = () => {
  historyTrainer.value = null
}

// Noms lisibles des champs de l'historique
const historyLabels = {
  firstName: 'First Name',
  lastName: 'Last Name',
  email: 'Email',
  phone: 'Phone',
  countryId: 'Country',
  companyId: 'Company',
  specialty: 'Specialty',
  salesforceEmployeeId: 'Salesforce ID',
  active: 'Status'
}

// Valeurs lisibles : id du pays → nom, true/false → Active/Inactive
const formatHistoryValue = (field, value) => {
  if (field === 'companyId') {
    const company = companies.value.find(c => c.id === Number(value))
    return company ? company.name : value
  }
  if (field === 'countryId') {
    const country = countries.value.find(c => c.id === Number(value))
    return country ? country.name : value
  }
  if (field === 'active') {
    return value === 'true' ? 'Active' : 'Inactive'
  }
  return value
}

// ----- Export Excel des formateurs affichés (avec les filtres) -----
const exporting = ref(false)

// Nom du fichier avec la date locale du jour, ex : trainers-2026-10-23.xlsx
const exportFileName = () => {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `trainers-${now.getFullYear()}-${month}-${day}.xlsx`
}

// Texte d'aide du bouton
const exportTitle = computed(() => filteredTrainers.value.length === 0
  ? 'No row to export'
  : `Exports the ${filteredTrainers.value.length} rows currently displayed`)

// Télécharge le fichier : lien <a> temporaire vers le Blob reçu du backend.
// On envoie les ids de la liste affichée (même liste que le v-for), dans l'ordre de l'écran.
const exportToExcel = async () => {
  errorMessage.value = ''
  exporting.value = true
  try {
    const blob = await exportTrainers(filteredTrainers.value.map(t => t.id))
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = exportFileName()
    link.click()
    URL.revokeObjectURL(url)
  } catch {
    // Avec responseType 'blob', le corps d'erreur n'est pas du JSON lisible : message générique
    errorMessage.value = 'Export failed. Please try again.'
  } finally {
    exporting.value = false
  }
}
// ----- Synchronisation des formateurs internes avec Salesforce -----
const syncing = ref(false)
const syncResult = ref(null)   // résumé affiché dans une fenêtre (null = fermée)

// Même méthode que la tâche de nuit ; Salesforce indisponible → message dans le bandeau rouge, rien n'est modifié
const syncWithSalesforce = async () => {
  errorMessage.value = ''
  syncing.value = true
  try {
    syncResult.value = await syncTrainersWithSalesforce()
    trainers.value = await getTrainers()   // on recharge la liste (mises à jour, désactivations)
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    syncing.value = false
  }
}

// ----- Pagination (dans le navigateur : on découpe la liste filtrée) -----
const PAGE_SIZE = 10
const currentPage = ref(1)

// Lignes de la page courante (les KPI et l'export utilisent toujours toute la liste filtrée)
const pagedTrainers = computed(() =>
  filteredTrainers.value.slice((currentPage.value - 1) * PAGE_SIZE, currentPage.value * PAGE_SIZE)
)

// Nouvelle recherche ou nouveau filtre (y compris Reset) → retour à la page 1
watch([searchQuery, selectedTypeCode, selectedCountryCode, selectedStatus], () => {
  currentPage.value = 1
})

// La liste a rétréci (désactivation, archivage…) → dernière page qui existe encore
watch(() => filteredTrainers.value.length, (length) => {
  const lastPage = Math.max(1, Math.ceil(length / PAGE_SIZE))
  if (currentPage.value > lastPage) currentPage.value = lastPage
})
</script>

<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <!-- Top Bar -->
    <header class="bg-gradient-to-r from-white via-white to-cream border-b border-mist sticky top-0 z-10 shadow-xs">
      <div class="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 min-h-[4.5rem] py-3 flex flex-wrap items-center justify-between gap-x-4 gap-y-3">
      <div class="flex items-center gap-4">
        <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink/70 hover:bg-cream focus:outline-none">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>

        <!-- Icône de la section (même icône que dans le menu) -->
        <div class="hidden sm:flex text-primary flex-shrink-0">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17 20h5v-2a3 3 0 00-5.356-1.857M17 20H7m10 0v-2c0-.656-.126-1.283-.356-1.857M7 20H2v-2a3 3 0 015.356-1.857M7 20v-2c0-.656.126-1.283.356-1.857m0 0a5.002 5.002 0 019.288 0M15 7a3 3 0 11-6 0 3 3 0 016 0zm6 3a2 2 0 11-4 0 2 2 0 014 0zM7 10a2 2 0 11-4 0 2 2 0 014 0z"/></svg>
        </div>
        <div class="space-y-0.5">
          <h1 class="text-xl font-bold tracking-tight text-ink leading-tight">
            Trainers
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/50">
            Internal and external trainers
          </p>
        </div>
      </div>

      <div class="flex items-center gap-3">
        <!-- Synchronisation des formateurs internes avec Salesforce (bouton secondaire) -->
        <button
          type="button"
          @click="syncWithSalesforce"
          :disabled="syncing"
          title="Update internal trainers from Salesforce (deactivates those who left)"
          class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-colors cursor-pointer disabled:opacity-50 disabled:cursor-wait"
        >
          <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15"/></svg>
          <span class="hidden sm:inline">{{ syncing ? 'Syncing...' : 'Sync with Salesforce' }}</span>
        </button>

        <!-- Export Excel des formateurs affichés (bouton secondaire) -->
        <button
          type="button"
          @click="exportToExcel"
          :disabled="exporting || filteredTrainers.length === 0"
          :title="exportTitle"
          class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-colors cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
        >
          <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-4l-4 4m0 0l-4-4m4 4V4"/></svg>
          <span class="hidden sm:inline">{{ exporting ? 'Exporting...' : 'Export to Excel' }}</span>
        </button>

        <RouterLink
          to="/trainers/new"
          class="bg-primary hover:bg-primary-dark text-white px-4 py-2.5 rounded-lg text-xs font-semibold shadow-xs flex items-center gap-2 transition-colors cursor-pointer"
        >
          <svg class="w-4 h-4 stroke-[2]" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
          <span class="hidden sm:inline">Add trainer</span>
        </RouterLink>
      </div>
      </div>
    </header>

    <!-- Main Body -->
    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pt-4 pb-6 sm:pt-5 sm:pb-8 space-y-4">

      <!-- Message d'erreur -->
      <div v-if="errorMessage" class="sticky top-[calc(4.5rem+1px)] z-[5] bg-white border border-coral/40 border-l-4 border-l-coral text-coral shadow-sm text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>

      <!-- KPI Cards -->
      <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div class="bg-white p-5 rounded-lg border border-mist shadow-xs">
          <p class="text-xs font-semibold text-ink/50">Internal</p>
          <p class="text-2xl font-semibold text-ink mt-1">{{ internalCount }}</p>
        </div>
        <div class="bg-white p-5 rounded-lg border border-mist shadow-xs">
          <p class="text-xs font-semibold text-ink/50">External</p>
          <p class="text-2xl font-semibold text-ink mt-1">{{ externalCount }}</p>
        </div>
      </div>

      <!-- Filter & Search Toolbar -->
      <div class="-mt-2 bg-white p-4 rounded-lg shadow-xs border border-mist flex flex-col md:flex-row gap-3 items-stretch md:items-center justify-between">
        <div class="flex flex-col sm:flex-row gap-3 items-stretch sm:items-center flex-1">

          <div class="relative flex-1">
            <span class="absolute inset-y-0 left-0 flex items-center pl-3.5 pointer-events-none text-ink/40">
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"/></svg>
            </span>
            <input
              v-model="searchQuery"
              type="text"
              placeholder="Search by name, email, company or specialty..."
              class="w-full pl-10 pr-4 py-2 border border-mist rounded-md text-xs text-ink focus:outline-none focus:ring-2 focus:ring-primary focus:border-transparent transition-colors placeholder:text-ink/40"
            />
          </div>

          <!-- Types de formateur : venant de la base -->
          <select v-model="selectedTypeCode" class="border border-mist rounded-md px-3 py-2 text-xs text-ink bg-white focus:outline-none focus:ring-2 focus:ring-primary cursor-pointer">
            <option value="ALL">All trainer types</option>
            <option v-for="type in trainerTypes" :key="type.id" :value="type.code">{{ type.label }}</option>
          </select>

          <!-- Pays : venant de la base -->
          <select v-model="selectedCountryCode" class="border border-mist rounded-md px-3 py-2 text-xs text-ink bg-white focus:outline-none focus:ring-2 focus:ring-primary cursor-pointer">
            <option value="ALL">All countries</option>
            <option v-for="country in countries" :key="country.id" :value="country.abbreviation">
              {{ country.name }} ({{ country.abbreviation }})
            </option>
          </select>

          <select v-model="selectedStatus" class="border border-mist rounded-md px-3 py-2 text-xs text-ink bg-white focus:outline-none focus:ring-2 focus:ring-primary cursor-pointer font-semibold">
            <option value="ALL">All statuses</option>
            <option value="ACTIVE">Active only</option>
            <option value="INACTIVE">Inactive only</option>
          </select>

          <button
            v-if="searchQuery || selectedTypeCode !== 'ALL' || selectedCountryCode !== 'ALL' || selectedStatus !== 'ACTIVE'"
            @click="resetFilters"
            class="text-xs font-semibold text-coral hover:underline px-2 py-1 cursor-pointer"
          >
            Reset
          </button>
        </div>
      </div>

      <!-- Data Table -->
      <div class="bg-white rounded-lg shadow-xs border border-mist overflow-hidden">
        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse min-w-[700px]">
            <thead class="bg-cream border-b border-mist text-xs font-bold text-primary-dark uppercase tracking-wider">
              <tr>
                <th class="py-4 px-6">Trainer</th>
                <th class="py-4 px-6">Country</th>
                <th class="py-4 px-6">Company</th>
                <th class="py-4 px-6">Specialty</th>
                <th class="py-4 px-6 text-right">Actions</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-mist/60 text-sm">
              <!-- Toute la ligne ouvre la fiche du formateur -->
              <tr
                v-for="trainer in pagedTrainers"
                :key="trainer.id"
                @click="openProfile(trainer)"
                class="hover:bg-cream/50 transition-colors cursor-pointer"
              >
                <!-- Formateur -->
                <td class="py-4 px-6">
                  <div class="flex items-center gap-3.5">
                    <!-- Avatar + pastille de statut (verte : actif, corail : inactif) -->
                    <div class="relative flex-shrink-0" :title="trainer.active ? 'Active' : 'Inactive'">
                      <div class="w-9 h-9 rounded-full bg-primary-dark/10 text-primary-dark font-bold flex items-center justify-center text-xs">
                        {{ trainer.firstName.charAt(0) }}{{ trainer.lastName.charAt(0) }}
                      </div>
                      <span :class="trainer.active ? 'bg-primary' : 'bg-coral'" class="absolute -bottom-0.5 -right-0.5 w-3 h-3 rounded-full ring-2 ring-white"></span>
                      <span class="sr-only">{{ trainer.active ? 'Active' : 'Inactive' }}</span>
                    </div>
                    <div class="min-w-0">
                      <RouterLink
                        :to="`/trainers/${trainer.id}`"
                        @click.stop
                        :title="`${trainer.firstName} ${trainer.lastName}`"
                        class="block font-semibold text-primary-dark truncate hover:underline"
                      >
                        {{ trainer.firstName }} {{ trainer.lastName }}
                      </RouterLink>
                      <p class="text-xs text-ink/50 truncate" :title="trainer.email">{{ trainer.email }}</p>
                      <p v-if="trainer.phone" class="text-[11px] text-ink/70 font-medium flex items-center gap-1"><svg class="w-3 h-3 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 5a2 2 0 012-2h3.28a1 1 0 01.948.684l1.498 4.493a1 1 0 01-.502 1.21l-2.257 1.13a11.042 11.042 0 005.516 5.516l1.13-2.257a1 1 0 011.21-.502l4.493 1.498a1 1 0 01.684.949V19a2 2 0 01-2 2h-1C9.716 21 3 14.284 3 6V5z"/></svg> {{ trainer.phone }}</p>
                    </div>
                  </div>
                </td>

                <!-- Pays -->
                <td class="py-4 px-6">
                  <span class="bg-cream text-primary-dark border border-mist px-2 py-0.5 rounded-md text-xs font-bold">
                    {{ trainer.countryCode }}
                  </span>
                </td>

                <!-- Entreprise -->
                <td class="py-4 px-6 font-medium text-ink">
                  <div v-if="trainer.trainerTypeCode === 'INTERNAL'" class="flex items-center gap-1.5 text-xs text-ink/60">
                    <span class="w-2 h-2 rounded-full bg-primary"></span>
                    Spoon Consulting
                  </div>
                  <div v-else>
                    <p class="text-xs font-bold text-primary-dark">{{ trainer.companyName || '—' }}</p>
                    <p v-if="trainer.companyEmail" class="text-[11px] text-ink/50">{{ trainer.companyEmail }}</p>
                  </div>
                </td>

                <!-- Spécialité -->
                <td class="py-4 px-6">
                  <span class="bg-cream text-primary-dark border border-mist px-2.5 py-1 rounded-md text-xs font-medium inline-block">
                    {{ trainer.specialty }}
                  </span>
                </td>

                <!-- Actions -->
                <td class="py-4 px-6 text-right whitespace-nowrap">
                  <!-- @click.stop : les actions de la ligne n'ouvrent pas la fiche -->
                  <div class="inline-flex items-center justify-end gap-1">
                  <button @click.stop="openHistory(trainer)" class="text-ink/40 hover:text-primary-dark p-1 transition-colors cursor-pointer" title="History" aria-label="History">
                    <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
                  </button>
                  <!-- Le formulaire de modification s'adapte au type (interne : spécialité seulement) -->
                  <RouterLink
                    :to="`/trainers/${trainer.id}/edit`"
                    @click.stop
                    title="Edit" aria-label="Edit"
                    class="text-primary hover:text-primary-dark p-1 transition-colors cursor-pointer"
                  >
                    <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z"/></svg>
                  </RouterLink>
                  <button @click.stop="toggleStatus(trainer)"
                    :title="trainer.active ? 'Disable' : 'Enable'" :aria-label="trainer.active ? 'Disable' : 'Enable'"
                    :class="trainer.active ? 'text-coral/80 hover:text-coral' : 'text-ink/40 hover:text-primary'"
                    class="p-1 transition-colors cursor-pointer">
                    <svg v-if="trainer.active" class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M18.364 18.364A9 9 0 005.636 5.636m12.728 12.728A9 9 0 015.636 5.636m12.728 12.728L5.636 5.636"/></svg>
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
        <div v-else-if="filteredTrainers.length === 0" class="p-12 text-center text-ink/40 text-sm">
          No trainer matches your filters.
        </div>
      </div>

      <!-- Pagination de la liste filtrée -->
      <Pagination v-model:page="currentPage" :page-size="PAGE_SIZE" :total="filteredTrainers.length" />

      <!-- Résumé de la synchronisation avec Salesforce -->
      <div v-if="syncResult"
           class="fixed inset-0 z-50 bg-ink/40 flex items-center justify-center p-4"
           @click.self="syncResult = null">
        <div class="bg-cream rounded-lg w-full max-w-md max-h-[85vh] overflow-y-auto shadow-lg">
          <div class="flex items-center justify-between px-6 py-4 border-b border-mist bg-white rounded-t-lg">
            <h2 class="text-sm font-bold text-primary-dark">Salesforce sync</h2>
            <button @click="syncResult = null" class="text-ink/50 hover:text-ink cursor-pointer p-1" aria-label="Close"><svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12"/></svg></button>
          </div>
          <div class="p-6 space-y-4">
            <!-- Les nombres -->
            <div class="grid grid-cols-2 gap-2 text-xs">
              <div class="bg-white border border-mist rounded-lg px-3 py-2"><span class="font-bold text-primary-dark">{{ syncResult.checked }}</span> checked</div>
              <div class="bg-white border border-mist rounded-lg px-3 py-2"><span class="font-bold text-primary">{{ syncResult.updated }}</span> updated</div>
              <div class="bg-white border border-mist rounded-lg px-3 py-2"><span class="font-bold text-coral">{{ syncResult.deactivated }}</span> deactivated</div>
              <div class="bg-white border border-mist rounded-lg px-3 py-2"><span class="font-bold text-ink/70">{{ syncResult.unchanged }}</span> unchanged</div>
              <div class="bg-white border border-mist rounded-lg px-3 py-2 col-span-2"><span class="font-bold text-ink/50">{{ syncResult.skippedInactive }}</span> skipped (inactive, never reactivated automatically)</div>
            </div>

            <!-- À traiter : bloqués par une session proche, ou en erreur -->
            <div v-if="syncResult.toHandle.length">
              <p class="text-xs font-semibold text-coral mb-1">To handle ({{ syncResult.toHandle.length }})</p>
              <ul class="bg-white border border-mist rounded-lg divide-y divide-mist">
                <li v-for="item in syncResult.toHandle" :key="item.trainerId" class="px-3 py-2 text-xs">
                  <RouterLink :to="`/trainers/${item.trainerId}`" class="font-semibold text-primary-dark hover:underline">{{ item.name }}</RouterLink>
                  <p class="text-ink/60">{{ item.reason }}</p>
                </li>
              </ul>
            </div>
            <p v-else class="text-xs text-ink/60">Nothing to handle.</p>

            <div class="flex justify-end">
              <button @click="syncResult = null"
                class="px-4 py-2 rounded-lg text-xs font-semibold border border-mist bg-white text-ink/70 hover:bg-cream transition-colors cursor-pointer">
                Close
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- Fenêtre de l'historique -->
      <div v-if="historyTrainer"
           class="fixed inset-0 z-50 bg-ink/40 flex items-center justify-center p-4"
           @click.self="closeHistory">
        <div class="bg-cream rounded-lg w-full max-w-4xl max-h-[85vh] overflow-y-auto shadow-lg">
          <div class="flex items-center justify-between px-6 py-4 border-b border-mist bg-white rounded-t-lg">
            <h2 class="text-sm font-bold text-primary-dark">
              History — {{ historyTrainer.firstName }} {{ historyTrainer.lastName }}
            </h2>
            <button @click="closeHistory" class="text-ink/50 hover:text-ink cursor-pointer p-1" aria-label="Close"><svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12"/></svg></button>
          </div>
          <div class="p-4 space-y-4">
            <!-- Changements de statut (désactivation / réactivation), au-dessus du tableau du contenu -->
            <HistoryTimeline status-only entity="TRAINER" :entity-id="historyTrainer.id" />
            <HistoryTable
              entity="TRAINER"
              :entity-id="historyTrainer.id"
              :labels="historyLabels"
              :format-value="formatHistoryValue"
            />
          </div>
        </div>
      </div>

    </main>
  </MainLayout>
</template>