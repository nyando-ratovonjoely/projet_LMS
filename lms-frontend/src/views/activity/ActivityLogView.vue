<script setup>
import { ref, onMounted } from 'vue'
import MainLayout from '../../layouts/MainLayout.vue'
import Pagination from '../../components/Pagination.vue'
import { getErrorMessage } from '../../services/api'
import { getActivityLog } from '../../services/activityLogService'
import { getAdmins } from '../../services/adminService'

// Journal d'activité : lecture seule. Contrairement aux autres listes, les filtres et la pagination
// sont faits par le BACKEND (le journal grandit sans cesse) : chaque changement recharge une page.

const PAGE_SIZE = 20

// ----- Données de la page -----
const rows = ref([])        // lignes de la page courante
const total = ref(0)        // nombre total de lignes (tous filtres appliqués)
const admins = ref([])      // pour le filtre par admin (admins inactifs compris)
const loading = ref(true)
const errorMessage = ref('')

// ----- Filtres (vides = pas de filtre ; dates vides = les 7 derniers jours, décidés par le backend) -----
const filters = ref({ admin: '', entityType: '', action: '', from: '', to: '', search: '' })
const currentPage = ref(1)

// Types d'élément et d'action proposés (codes de l'API → textes de l'écran)
const entityTypes = [
  { code: 'COMPANY', label: 'Company' },
  { code: 'TRAINER', label: 'Trainer' },
  { code: 'TRAINING', label: 'Training' },
  { code: 'LEARNING_PATH', label: 'Learning path' },
  { code: 'TRAINING_SESSION', label: 'Session' },
  { code: 'QUIZ', label: 'Quiz' },
  { code: 'ADMIN', label: 'Administrator' }
]
const actionKinds = [
  { code: 'CREATED', label: 'Created' },
  { code: 'UPDATED', label: 'Updated' },
  { code: 'STATUS', label: 'Status changes' }
]
const entityTypeLabel = (code) => {
  const type = entityTypes.find(t => t.code === code)
  return type ? type.label : code
}

// Charge la page courante avec les filtres
const load = async () => {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getActivityLog({ ...filters.value, page: currentPage.value, size: PAGE_SIZE })
    rows.value = result.items
    total.value = result.total
    // Période réellement utilisée : affichée dans les champs date (7 derniers jours par défaut)
    filters.value.from = result.from
    filters.value.to = result.to
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  try {
    admins.value = await getAdmins()
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
  await load()
})

// Un filtre a changé → retour à la page 1 et rechargement
const applyFilters = () => {
  currentPage.value = 1
  load()
}

// Changement de page → rechargement de cette page
const changePage = (page) => {
  currentPage.value = page
  load()
}

const resetFilters = () => {
  filters.value = { admin: '', entityType: '', action: '', from: '', to: '', search: '' }
  applyFilters()
}

// ----- Affichage -----

// Ex : "2 Dec 2026, 14:32"
const formatDateTime = (date) => new Date(date).toLocaleString('en-GB', {
  day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit'
})

// Page de l'élément (null si l'élément n'existe plus : le nom reste en texte simple)
const linkOf = (row) => {
  if (!row.entityName) return null
  switch (row.entityType) {
    case 'TRAINER': return `/trainers/${row.entityId}`
    case 'TRAINING': return `/formations/${row.linkId}`
    case 'QUIZ': return `/formations/${row.linkId}`        // le quiz est dans le détail de sa formation
    case 'TRAINING_SESSION': return '/sessions'
    case 'LEARNING_PATH': return '/learning-paths'
    case 'COMPANY': return '/companies'
    case 'ADMIN': return '/administrators'
    default: return null
  }
}
</script>

<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <!-- Top Bar -->
    <header class="bg-white border-b border-mist sticky top-0 z-10 shadow-xs">
      <div class="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 min-h-[7rem] py-4 flex flex-wrap items-center justify-between gap-x-4 gap-y-3">
      <div class="flex items-center gap-4">
        <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-gray-600 hover:bg-cream focus:outline-none">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>

        <div class="space-y-0.5">
          <h1 class="text-base sm:text-lg font-bold text-primary-dark uppercase tracking-wider leading-tight">
            Activity Log
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/60">
            What the Learning team did, and when: every change, from the most recent
          </p>
        </div>
      </div>
      </div>
    </header>

    <!-- Main Body -->
    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-8">

      <!-- Message d'erreur -->
      <div v-if="errorMessage" class="bg-coral/10 border border-coral/30 text-coral text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>

      <!-- Filter & Search Toolbar (chaque changement recharge la page 1) -->
      <div class="bg-white p-4 rounded-xl shadow-xs border border-mist flex flex-col gap-3">
        <div class="flex flex-col sm:flex-row gap-3 items-stretch sm:items-center">
          <div class="relative flex-1">
            <span class="absolute inset-y-0 left-0 flex items-center pl-3.5 pointer-events-none text-ink/40">
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"/></svg>
            </span>
            <!-- .lazy : recherche lancée avec Entrée ou en quittant le champ (pas à chaque lettre) -->
            <input
              v-model.lazy="filters.search"
              @change="applyFilters"
              type="text"
              placeholder="Search by element name..."
              class="w-full pl-10 pr-4 py-2 border border-mist rounded-lg text-xs text-ink focus:outline-none focus:ring-2 focus:ring-primary focus:border-transparent transition-all placeholder:text-ink/40"
            />
          </div>

          <!-- Admins : venant de la base (inactifs compris), plus "System" -->
          <select v-model="filters.admin" @change="applyFilters" class="border border-mist rounded-lg px-3 py-2 text-xs text-ink bg-white focus:outline-none focus:ring-2 focus:ring-primary cursor-pointer">
            <option value="">All Authors</option>
            <option v-for="admin in admins" :key="admin.id" :value="String(admin.id)">{{ admin.firstName }} {{ admin.lastName }}</option>
            <option value="SYSTEM">System (automatic)</option>
          </select>

          <select v-model="filters.entityType" @change="applyFilters" class="border border-mist rounded-lg px-3 py-2 text-xs text-ink bg-white focus:outline-none focus:ring-2 focus:ring-primary cursor-pointer">
            <option value="">All Elements</option>
            <option v-for="type in entityTypes" :key="type.code" :value="type.code">{{ type.label }}</option>
          </select>

          <select v-model="filters.action" @change="applyFilters" class="border border-mist rounded-lg px-3 py-2 text-xs text-ink bg-white focus:outline-none focus:ring-2 focus:ring-primary cursor-pointer">
            <option value="">All Actions</option>
            <option v-for="kind in actionKinds" :key="kind.code" :value="kind.code">{{ kind.label }}</option>
          </select>
        </div>

        <div class="flex flex-col sm:flex-row gap-3 items-stretch sm:items-center">
          <label class="text-[11px] font-bold uppercase tracking-wider text-ink/50">From</label>
          <input v-model="filters.from" @change="applyFilters" type="date"
            class="border border-mist rounded-lg px-3 py-2 text-xs text-ink bg-white focus:outline-none focus:ring-2 focus:ring-primary cursor-pointer"/>
          <label class="text-[11px] font-bold uppercase tracking-wider text-ink/50">To</label>
          <input v-model="filters.to" @change="applyFilters" type="date"
            class="border border-mist rounded-lg px-3 py-2 text-xs text-ink bg-white focus:outline-none focus:ring-2 focus:ring-primary cursor-pointer"/>
          <span class="text-[11px] text-ink/50 sm:ml-auto">{{ total }} {{ total === 1 ? 'action' : 'actions' }}</span>
          <button @click="resetFilters" class="text-xs font-semibold text-coral hover:underline px-2 py-1 cursor-pointer">
            Reset
          </button>
        </div>
      </div>

      <!-- Data Table -->
      <div class="bg-white rounded-xl shadow-xs border border-mist overflow-hidden">
        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse min-w-[800px]">
            <thead class="bg-cream border-b border-mist text-xs font-bold text-primary-dark uppercase tracking-wider">
              <tr>
                <th class="py-4 px-6">Date</th>
                <th class="py-4 px-6">Author</th>
                <th class="py-4 px-6">Element</th>
                <th class="py-4 px-6">Action</th>
                <th class="py-4 px-6">Detail</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-mist/60 text-sm">
              <tr v-for="row in rows" :key="row.id" class="hover:bg-cream/50 transition-colors">
                <!-- Date et heure -->
                <td class="py-3 px-6 text-xs text-ink/70 whitespace-nowrap">{{ formatDateTime(row.occurredAt) }}</td>

                <!-- Auteur : "System" en style discret -->
                <td class="py-3 px-6 text-xs whitespace-nowrap">
                  <span v-if="row.system" class="italic text-ink/40">{{ row.author }}</span>
                  <span v-else class="font-semibold text-primary-dark">{{ row.author }}</span>
                </td>

                <!-- Élément : type + nom (lien vers sa page quand elle existe) -->
                <td class="py-3 px-6 text-xs">
                  <span class="bg-cream text-primary-dark border border-mist px-2 py-0.5 rounded text-[10px] font-bold uppercase mr-2">
                    {{ entityTypeLabel(row.entityType) }}
                  </span>
                  <RouterLink v-if="linkOf(row)" :to="linkOf(row)" class="font-semibold text-primary hover:underline">
                    {{ row.entityName }}
                  </RouterLink>
                  <span v-else class="text-ink/50">{{ row.entityName || '—' }}</span>
                </td>

                <!-- Action -->
                <td class="py-3 px-6 text-xs font-semibold text-ink whitespace-nowrap">{{ row.action }}</td>

                <!-- Détail : champs modifiés ou commentaire du statut -->
                <td class="py-3 px-6 text-xs text-ink/60">{{ row.detail || '' }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-if="loading" class="p-12 text-center text-ink/40 text-sm">
          Loading...
        </div>
        <div v-else-if="rows.length === 0" class="p-12 text-center text-ink/40 text-sm">
          No action matches your filtering criteria.
        </div>
      </div>

      <!-- Pagination : le total vient du backend, chaque page est rechargée -->
      <Pagination :page="currentPage" @update:page="changePage" :page-size="PAGE_SIZE" :total="total" />

    </main>
  </MainLayout>
</template>
