<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import MainLayout from '../../layouts/MainLayout.vue'
import { showToast } from '../../components/Toast.vue'
import Pagination from '../../components/Pagination.vue'
import HistoryTimeline from '../../components/history/HistoryTimeline.vue'
import { getErrorMessage } from '../../services/api'
import { getReferences } from '../../services/referenceService'
import { getTrainings } from '../../services/trainingService'
import {
  getLearningPaths, getLearningPath, publishLearningPath, archiveLearningPath
} from '../../services/learningPathService'

// ----- Données de la page -----
const paths = ref([])        // parcours (liste)
const trainings = ref([])    // formations (pour afficher les titres dans l'accordéon)
const statuses = ref([])     // statuts des parcours (filtre)
const details = ref({})      // détails déjà chargés : { idDuParcours: détail }
const loading = ref(true)
const errorMessage = ref('')

// Au chargement : parcours, formations et statuts
onMounted(async () => {
  try {
    paths.value = await getLearningPaths()
    trainings.value = await getTrainings()
    const references = await getReferences()
    statuses.value = references.learningPathStatuses
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
})

// ----- Filtres -----
const searchQuery = ref('')
const selectedStatus = ref('ALL')   // 'ALL' = tous sauf les archivés

const filteredPaths = computed(() => {
  const query = searchQuery.value.toLowerCase().trim()
  return paths.value.filter(p => {
    const matchesSearch = !query || p.name.toLowerCase().includes(query)
    const matchesStatus = selectedStatus.value === 'ALL'
      ? p.statusCode !== 'ARCHIVED'
      : p.statusCode === selectedStatus.value
    return matchesSearch && matchesStatus
  })
})

// ----- KPI -----

// Parcours non archivés
const activePaths = computed(() => paths.value.filter(p => p.statusCode !== 'ARCHIVED'))

// Nombre de formations DIFFÉRENTES utilisées dans les parcours non archivés
const coveredFormationsCount = computed(() => {
  const ids = new Set()
  for (const path of activePaths.value) {
    if (path.trainingIds) {
      for (const id of path.trainingIds.split(',')) ids.add(id)
    }
  }
  return ids.size
})

// ----- Accordéon -----
const openIds = ref([])
const isOpen = (id) => openIds.value.includes(id)

// Ouvre ou ferme une carte ; à la première ouverture, on charge son détail
const toggleOpen = async (id) => {
  if (isOpen(id)) {
    openIds.value = openIds.value.filter(openId => openId !== id)
    return
  }
  openIds.value.push(id)
  if (!details.value[id]) {
    try {
      details.value[id] = await getLearningPath(id)
    } catch (error) {
      errorMessage.value = getErrorMessage(error)
    }
  }
}

// Formation à partir de son id (pour afficher titre, catégorie, durée)
const trainingById = (id) => trainings.value.find(t => t.id === id)

// ----- Actions -----

// Recharge la liste, et oublie le détail du parcours modifié (il sera rechargé)
const reload = async (id) => {
  paths.value = await getLearningPaths()
  delete details.value[id]
  if (isOpen(id)) details.value[id] = await getLearningPath(id)
}

const publish = async (path) => {
  errorMessage.value = ''
  try {
    await publishLearningPath(path.id)
    await reload(path.id)
    showToast(path.statusCode === 'ARCHIVED' ? 'Learning path republished.' : 'Learning path published.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

const archive = async (path) => {
  if (!confirm(`Archive "${path.name}"? It will be hidden from the list and can be republished later.`)) {
    return
  }
  errorMessage.value = ''
  try {
    await archiveLearningPath(path.id)
    await reload(path.id)
    showToast('Learning path archived.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

// ----- Historique simple (un parcours à la fois) -----
const historyPathId = ref(null)

const toggleHistory = (path) => {
  historyPathId.value = historyPathId.value === path.id ? null : path.id
}

// Libellés des champs enregistrés dans l'historique (méthode snapshot de LearningPathService)
const historyLabels = {
  name: 'Name',
  description: 'Description',
  structure: 'Structure'
}
// ----- Pagination (dans le navigateur : on découpe la liste filtrée) -----
const PAGE_SIZE = 10
const currentPage = ref(1)

// Lignes de la page courante (les KPI et l'export utilisent toujours toute la liste filtrée)
const pagedPaths = computed(() =>
  filteredPaths.value.slice((currentPage.value - 1) * PAGE_SIZE, currentPage.value * PAGE_SIZE)
)

// Nouvelle recherche ou nouveau filtre (y compris Reset) → retour à la page 1
watch([searchQuery, selectedStatus], () => {
  currentPage.value = 1
})

// La liste a rétréci (désactivation, archivage…) → dernière page qui existe encore
watch(() => filteredPaths.value.length, (length) => {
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
        <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink hover:bg-cream">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>

        <!-- Icône de la section (même icône que dans le menu) -->
        <div class="hidden sm:flex text-primary flex-shrink-0">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 20l-5.447-2.724A1 1 0 013 16.382V5.618a1 1 0 011.447-.894L9 7m0 13l6-3m-6 3V7m6 10l4.553 2.276A1 1 0 0021 18.382V7.618a1 1 0 00-.553-.894L15 4m0 13V4m0 0L9 7"/></svg>
        </div>
        <div class="space-y-0.5">
          <h1 class="text-xl font-bold tracking-tight text-ink leading-tight">
            Learning paths
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/50">
            Ordered sequences of trainings
          </p>
        </div>
      </div>

      <RouterLink
        to="/learning-paths/new"
        class="bg-primary hover:bg-primary-dark text-white px-4 py-2.5 rounded-lg text-xs font-semibold shadow-xs flex items-center gap-2 transition-colors cursor-pointer"
      >
        <svg class="w-4 h-4 stroke-[2]" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
        <span class="hidden sm:inline">Add learning path</span>
      </RouterLink>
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
        <div class="bg-white p-5 rounded-lg border border-mist shadow-xs flex items-center justify-between">
          <div>
            <p class="text-xs font-semibold text-ink/50">Total learning paths</p>
            <p class="text-2xl font-semibold text-ink mt-1">{{ activePaths.length }}</p>
          </div>
        </div>

        <div class="bg-white p-5 rounded-lg border border-mist shadow-xs flex items-center justify-between">
          <div>
            <p class="text-xs font-semibold text-ink/50">Trainings covered</p>
            <p class="text-2xl font-semibold text-ink mt-1">{{ coveredFormationsCount }}</p>
          </div>
        </div>
      </div>

      <!-- Recherche + filtre de statut -->
      <div class="-mt-2 bg-white p-4 rounded-lg shadow-xs border border-mist flex flex-col sm:flex-row items-stretch sm:items-center gap-3">
        <div class="relative flex-1">
          <span class="absolute inset-y-0 left-0 flex items-center pl-3.5 pointer-events-none text-ink/40">
            <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"/></svg>
          </span>
          <input
            v-model="searchQuery"
            type="text"
            placeholder="Search by path name..."
            class="w-full pl-10 pr-4 py-2 border border-mist rounded-md text-xs text-ink focus:outline-none focus:ring-2 focus:ring-primary"
          />
        </div>
        <select v-model="selectedStatus" class="border border-mist rounded-md px-3 py-2 text-xs text-ink bg-white focus:ring-2 focus:ring-primary cursor-pointer font-semibold">
          <option value="ALL">All (except archived)</option>
          <option v-for="s in statuses" :key="s.id" :value="s.code">{{ s.label }} Only</option>
        </select>
      </div>

      <!-- Liste des parcours (accordéon) -->
      <div class="space-y-3">
        <div v-if="loading" class="p-12 text-center text-ink/40 text-sm bg-white rounded-lg border border-mist">
          Loading...
        </div>
        <div v-else-if="paths.length === 0" class="p-12 text-center text-ink/40 text-sm bg-white rounded-lg border border-mist">
          No learning path created yet. Click "Add learning path" to build your first one.
        </div>
        <div v-else-if="filteredPaths.length === 0" class="p-12 text-center text-ink/40 text-sm bg-white rounded-lg border border-mist">
          No learning path matches your filters.
        </div>

        <div v-for="path in pagedPaths" :key="path.id" class="bg-white rounded-lg border border-mist shadow-xs overflow-hidden">
          <button
            type="button"
            @click="toggleOpen(path.id)"
            class="w-full flex items-center justify-between gap-3 px-5 py-4 text-left cursor-pointer hover:bg-cream/50 transition-colors"
          >
            <div class="min-w-0">
              <div class="flex items-center gap-2">
                <p class="text-sm font-bold text-primary-dark truncate" :title="path.name">{{ path.name }}</p>
                <span class="inline-flex items-center gap-1.5 text-xs text-ink/60 flex-shrink-0">
                  <span class="w-1.5 h-1.5 rounded-full" :class="{ 'bg-primary': path.statusCode === 'PUBLISHED', 'bg-gold': path.statusCode === 'DRAFT', 'bg-ink/30': path.statusCode === 'ARCHIVED' }"></span>{{ path.statusLabel }}
                </span>
              </div>
              <p v-if="path.description" class="text-xs text-ink/50 mt-0.5 truncate" :title="path.description">{{ path.description }}</p>
            </div>
            <div class="flex items-center gap-3 flex-shrink-0">
              <span class="text-xs font-semibold text-ink/50">
                {{ path.sectionCount }} {{ path.sectionCount === 1 ? 'section' : 'sections' }} · {{ path.trainingCount }} {{ path.trainingCount === 1 ? 'training' : 'trainings' }} · {{ path.totalDays }} {{ path.totalDays === 1 ? 'day' : 'days' }}
              </span>
              <svg :class="isOpen(path.id) ? 'rotate-180' : ''" class="w-3.5 h-3.5 text-ink/40 transition-transform" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
              </svg>
            </div>
          </button>

          <!-- Contenu déplié : sections et formations -->
          <div v-if="isOpen(path.id)" class="px-5 pb-4 border-t border-mist/60 pt-3 space-y-4">

            <div v-if="!details[path.id]" class="text-xs text-ink/40 italic">Loading...</div>

            <template v-else>
              <div v-for="(section, si) in details[path.id].sections" :key="section.id" class="space-y-2">
                <p class="text-xs font-semibold text-primary-dark">
                  {{ si + 1 }}. {{ section.title }}
                </p>
                <ol class="space-y-2">
                  <li v-for="(trainingId, fi) in section.trainingIds" :key="trainingId" class="flex items-center gap-3 bg-cream border border-mist rounded-lg px-3 py-2">
                    <span class="w-6 h-6 rounded-md bg-primary text-white text-[11px] font-bold flex items-center justify-center flex-shrink-0">
                      {{ si + 1 }}.{{ fi + 1 }}
                    </span>
                    <div v-if="trainingById(trainingId)" class="min-w-0 flex-1">
                      <RouterLink :to="`/formations/${trainingId}`" :title="trainingById(trainingId).title" class="text-xs font-semibold text-primary-dark hover:underline truncate text-left block">
                        {{ trainingById(trainingId).title }}
                      </RouterLink>
                      <p class="text-[11px] text-ink/50">
                        {{ trainingById(trainingId).categoryLabel }} · {{ trainingById(trainingId).numberOfDays }} {{ trainingById(trainingId).numberOfDays === 1 ? 'day' : 'days' }}
                        <span v-if="trainingById(trainingId).statusCode !== 'PUBLISHED'" class="text-coral font-semibold">
                          · {{ trainingById(trainingId).statusCode }}
                        </span>
                      </p>
                    </div>
                    <p v-else class="text-xs text-ink/40 italic">Unknown training (#{{ trainingId }})</p>
                  </li>
                </ol>
              </div>
            </template>

            <!-- Actions -->
            <!-- Ordre comme pour les sessions : Publish / Republish / Archive, puis History et Edit en icônes -->
            <div class="pt-2 flex justify-end items-center gap-3">
              <button
                v-if="path.statusCode === 'DRAFT'"
                @click="publish(path)"
                class="border border-primary/40 text-primary bg-white text-xs font-semibold px-3 py-1.5 rounded-lg hover:bg-primary/5 transition-colors cursor-pointer"
              >
                Publish
              </button>
              <button
                v-if="path.statusCode === 'ARCHIVED'"
                @click="publish(path)"
                class="border border-primary/40 text-primary bg-white text-xs font-semibold px-3 py-1.5 rounded-lg hover:bg-primary/5 transition-colors cursor-pointer"
              >
                Republish
              </button>
              <button
                v-if="path.statusCode !== 'ARCHIVED'"
                @click="archive(path)"
                title="Archive" aria-label="Archive"
                class="p-1 text-coral/80 hover:text-coral transition-colors cursor-pointer"
              >
                <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16"/></svg>
              </button>
              <!-- Historique (afficher / cacher) -->
              <button
                @click="toggleHistory(path)"
                :title="historyPathId === path.id ? 'Hide history' : 'History'"
                :aria-label="historyPathId === path.id ? 'Hide history' : 'History'"
                :class="historyPathId === path.id ? 'text-primary-dark' : 'text-ink/40'"
                class="p-1 hover:text-primary-dark transition-colors cursor-pointer"
              >
                <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
              </button>
              <!-- Modifier : disponible pour tous les statuts -->
              <RouterLink
                :to="`/learning-paths/${path.id}/edit`"
                title="Edit" aria-label="Edit"
                class="p-1 text-primary hover:text-primary-dark transition-colors cursor-pointer"
              >
                <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z"/></svg>
              </RouterLink>
            </div>

            <!-- Historique simple du parcours, sous les actions -->
            <HistoryTimeline
              v-if="historyPathId === path.id"
              entity="LEARNING_PATH"
              :entity-id="path.id"
              :labels="historyLabels"
            />
          </div>
        </div>
      </div>

      <!-- Pagination de la liste filtrée -->
      <Pagination v-model:page="currentPage" :page-size="PAGE_SIZE" :total="filteredPaths.length" />

    </main>
  </MainLayout>
</template>