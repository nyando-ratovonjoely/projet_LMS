<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import MainLayout from '../../layouts/MainLayout.vue'
import { showToast } from '../../components/Toast.vue'
import Pagination from '../../components/Pagination.vue'
import { getErrorMessage } from '../../services/api'
import { getTrainings, publishTraining, duplicateTraining, archiveTraining } from '../../services/trainingService'
import { getReferences } from '../../services/referenceService'

const router = useRouter()

// ----- Données de la page -----
const formations = ref([])   // formations venant de l'API
const categories = ref([])   // catégories de la base
const statuses = ref([])     // statuts de la base (DRAFT, PUBLISHED)
const loading = ref(true)
const errorMessage = ref('')

// Au chargement : formations, catégories et statuts
onMounted(async () => {
  try {
    formations.value = await getTrainings()
    const references = await getReferences()
    categories.value = references.trainingCategories
    statuses.value = references.trainingStatuses
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
})

// ----- Filtres -----
const searchQuery = ref('')
const selectedCategory = ref('ALL')   // id de la catégorie, ou 'ALL'
const selectedStatus = ref('ALL')     // code du statut, ou 'ALL'

const filteredFormations = computed(() => {
  return formations.value.filter(f => {
    const query = searchQuery.value.toLowerCase()
    const matchesSearch = !query ||
      f.title.toLowerCase().includes(query) ||
      (f.description && f.description.toLowerCase().includes(query))

    const matchesCategory = selectedCategory.value === 'ALL' || f.categoryId === selectedCategory.value

    // "ALL" = toutes sauf les archivées (cachées par défaut) ; sinon le statut choisi
    const matchesStatus = selectedStatus.value === 'ALL'
      ? f.statusCode !== 'ARCHIVED'
      : f.statusCode === selectedStatus.value

    return matchesSearch && matchesCategory && matchesStatus
  })
})

// KPI
const publishedCount = computed(() => formations.value.filter(f => f.statusCode === 'PUBLISHED').length)
const draftCount = computed(() => formations.value.filter(f => f.statusCode === 'DRAFT').length)
const totalCount = computed(() => formations.value.filter(f => f.statusCode !== 'ARCHIVED').length)

// Rôles cibles : la vue les renvoie en un seul texte "A|B|C" → liste ["A", "B", "C"]
const targetRoleList = (formation) => (formation.targetRoles ? formation.targetRoles.split('|') : [])

// Date lisible (ex : 01/10/2026)
const formatDate = (date) => new Date(date).toLocaleDateString()

// ----- Actions -----

// Publier une formation, puis recharger le catalogue
const publish = async (formation) => {
  errorMessage.value = ''
  try {
    await publishTraining(formation.id)
    formations.value = await getTrainings()
    showToast(formation.statusCode === 'ARCHIVED' ? 'Training republished.' : 'Training published.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

// Dupliquer une formation, puis recharger le catalogue
const duplicate = async (formation) => {
  errorMessage.value = ''
  try {
    await duplicateTraining(formation.id)
    formations.value = await getTrainings()
    showToast('Training duplicated.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

// Archiver une formation (après confirmation), puis recharger le catalogue
const archive = async (formation) => {
  if (!confirm(`Archive "${formation.title}"? It will be hidden from the catalog and can be republished later.`)) {
    return
  }
  errorMessage.value = ''
  try {
    await archiveTraining(formation.id)
    formations.value = await getTrainings()
    showToast('Training archived.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}
// ----- Pagination (dans le navigateur : on découpe la liste filtrée) -----
const PAGE_SIZE = 9   // (grille 3 × 3)
const currentPage = ref(1)

// Lignes de la page courante (les KPI et l'export utilisent toujours toute la liste filtrée)
const pagedFormations = computed(() =>
  filteredFormations.value.slice((currentPage.value - 1) * PAGE_SIZE, currentPage.value * PAGE_SIZE)
)

// Nouvelle recherche ou nouveau filtre (y compris Reset) → retour à la page 1
watch([searchQuery, selectedCategory, selectedStatus], () => {
  currentPage.value = 1
})

// La liste a rétréci (désactivation, archivage…) → dernière page qui existe encore
watch(() => filteredFormations.value.length, (length) => {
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
            Course Catalog
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/60">
            Manage, publish and organize training programs for consultants
          </p>
        </div>
      </div>

      <RouterLink
        to="/formations/new"
        class="bg-primary hover:bg-primary-dark text-white px-4 py-2.5 rounded-lg text-xs font-semibold shadow-xs flex items-center gap-2 transition-all cursor-pointer"
      >
        <svg class="w-4 h-4 stroke-[2]" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
        <span class="hidden sm:inline">Create Training</span>
      </RouterLink>
      </div>
    </header>

    <!-- Main Content -->
    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-8">

      <!-- Message d'erreur -->
      <div v-if="errorMessage" class="bg-coral/10 border border-coral/30 text-coral text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>

      <!-- KPI Cards -->
      <div class="grid grid-cols-1 sm:grid-cols-3 gap-5">
        <div class="bg-white p-5 rounded-xl border border-mist shadow-xs flex items-center justify-between">
          <div>
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Total Trainings</p>
            <p class="text-2xl font-extrabold text-primary-dark mt-1">{{ totalCount}}</p>
          </div>
          <div class="w-10 h-10 rounded-xl bg-primary-dark/10 text-primary-dark flex items-center justify-center font-bold text-xs"><svg class="w-5 h-5 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253"/></svg></div>
        </div>

        <div class="bg-white p-5 rounded-xl border border-mist shadow-xs flex items-center justify-between">
          <div>
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Published Catalog</p>
            <p class="text-2xl font-extrabold text-primary mt-1">{{ publishedCount }}</p>
          </div>
          <div class="w-10 h-10 rounded-xl bg-primary/10 text-primary flex items-center justify-center font-bold text-xs"><svg class="w-5 h-5 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/></svg></div>
        </div>

        <div class="bg-white p-5 rounded-xl border border-mist shadow-xs flex items-center justify-between">
          <div>
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Drafts in Progress</p>
            <p class="text-2xl font-extrabold text-gold mt-1">{{ draftCount }}</p>
          </div>
          <div class="w-10 h-10 rounded-xl bg-gold/15 text-gold flex items-center justify-center font-bold text-xs"><svg class="w-5 h-5 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M11 5H6a2 2 0 00-2 2v11a2 2 0 002 2h11a2 2 0 002-2v-5m-1.414-9.414a2 2 0 112.828 2.828L11.828 15H9v-2.828l8.586-8.586z"/></svg></div>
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
              placeholder="Search training title or description..."
              class="w-full pl-10 pr-4 py-2 border border-mist rounded-lg text-xs text-ink focus:outline-none focus:ring-2 focus:ring-primary"
            />
          </div>

          <!-- Catégories : venant de la base -->
          <select v-model="selectedCategory" class="border border-mist rounded-lg px-3 py-2 text-xs text-ink bg-white focus:ring-2 focus:ring-primary cursor-pointer">
            <option value="ALL">All Categories</option>
            <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.label }}</option>
          </select>

          <!-- Statuts : venant de la base -->
          <select v-model="selectedStatus" class="border border-mist rounded-lg px-3 py-2 text-xs text-ink bg-white focus:ring-2 focus:ring-primary cursor-pointer font-semibold">
            <option value="ALL">All (except archived)</option>
            <option v-for="s in statuses" :key="s.id" :value="s.code">{{ s.label }} Only</option>
          </select>
        </div>
      </div>

      <!-- Grid / Formation Cards -->
      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
        <div
          v-for="formation in pagedFormations"
          :key="formation.id"
          @click="router.push(`/formations/${formation.id}`)"
          class="bg-white rounded-xl border border-mist p-6 shadow-xs hover:shadow-md hover:border-primary/40 transition-all flex flex-col justify-between space-y-4 cursor-pointer"
        >
          <div class="space-y-3">
            <!-- Statut + durée -->
            <div class="flex items-center justify-between">
              <span
                :class="{
                  'bg-primary/10 text-primary border-primary/30': formation.statusCode === 'PUBLISHED',
                  'bg-gold/15 text-gold-dark border-gold/30': formation.statusCode === 'DRAFT',
                  'bg-coral/10 text-coral border-coral/30': formation.statusCode === 'ARCHIVED'

                }"
                class="px-2.5 py-1 rounded-full text-[10px] font-bold border uppercase tracking-wider"
              >
                {{ formation.statusCode }}
              </span>
              <span class="text-[11px] font-semibold text-ink/50">
                Created {{ formatDate(formation.createdAt) }}
              </span>
            </div>

            <!-- Titre et catégorie -->
            <div>
              <h3 class="font-bold text-sm text-primary-dark leading-snug line-clamp-2" :title="formation.title">{{ formation.title }}</h3>
              <p class="text-[11px] font-semibold text-primary mt-1">Category: {{ formation.categoryLabel }}</p>
            </div>

            <!-- Description -->
            <p class="text-xs text-ink/70 line-clamp-3 leading-relaxed" :title="formation.description">
              {{ formation.description || 'No description provided for this course.' }}
            </p>

            <!-- Public cible -->
            <div class="pt-2">
              <p class="text-[10px] font-bold text-ink/50 uppercase mb-1">Target Audience:</p>
              <div class="flex flex-wrap gap-1">
                <span
                  v-for="role in targetRoleList(formation)"
                  :key="role"
                  class="bg-cream text-primary-dark text-[10px] px-2 py-0.5 rounded border border-mist"
                >
                  {{ role }}
                </span>
              </div>
            </div>
          </div>

          <!-- Actions -->
          <div class="pt-4 border-t border-mist flex items-center justify-between gap-2">
            <button
              @click.stop="router.push(`/formations/${formation.id}/edit`)"
              class="text-xs font-bold text-primary hover:underline cursor-pointer"
            >
              Edit Course
            </button>

            <div class="flex items-center gap-2">
              <!-- DRAFT → PUBLISHED -->
              <button
                v-if="formation.statusCode === 'DRAFT'"
                @click.stop="publish(formation)"
                class="bg-primary-dark text-white text-[10px] font-bold px-3 py-1.5 rounded-lg hover:bg-primary transition-colors cursor-pointer"
              >
                Publish
              </button>
              <!-- ARCHIVED → PUBLISHED -->
              <button
                v-if="formation.statusCode === 'ARCHIVED'"
                @click.stop="publish(formation)"
                class="bg-primary-dark text-white text-[10px] font-bold px-3 py-1.5 rounded-lg hover:bg-primary transition-colors cursor-pointer"
              >
                Republish
              </button>
              <!-- DRAFT ou PUBLISHED → ARCHIVED -->
              <button
                v-if="formation.statusCode !== 'ARCHIVED'"
                @click.stop="archive(formation)"
                class="text-coral text-xs font-semibold hover:underline cursor-pointer"
              >
                Archive
              </button>
              <button
                @click.stop="duplicate(formation)"
                class="text-ink/50 hover:text-primary-dark text-xs font-semibold cursor-pointer"
                title="Duplicate Template"
              >
                <svg class="w-4 h-4 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 16H6a2 2 0 01-2-2V6a2 2 0 012-2h8a2 2 0 012 2v2m-6 12h8a2 2 0 002-2v-8a2 2 0 00-2-2h-8a2 2 0 00-2 2v8a2 2 0 002 2z"/></svg>
              </button>
            </div>
          </div>
        </div>
      </div>

      <div v-if="loading" class="p-12 text-center text-ink/40 text-sm bg-white rounded-xl border border-mist">
        Loading...
      </div>
      <div v-else-if="filteredFormations.length === 0" class="p-12 text-center text-ink/40 text-sm bg-white rounded-xl border border-mist">
        No courses match your filtering criteria.
      </div>

      <!-- Pagination de la liste filtrée -->
      <Pagination v-model:page="currentPage" :page-size="PAGE_SIZE" :total="filteredFormations.length" />

    </main>
  </MainLayout>
</template>