<script setup>
import { ref, computed, onMounted } from 'vue'
import MainLayout from '../layouts/MainLayout.vue'
import { getErrorMessage } from '../services/api'
import { getDashboard } from '../services/dashboardService'

// ----- Données venant de l'API (un seul appel) -----
const dashboard = ref(null)
const loading = ref(true)
const errorMessage = ref('')

onMounted(async () => {
  try {
    dashboard.value = await getDashboard()
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
})

// Raccourci vers les compteurs
const kpi = computed(() => dashboard.value.kpi)

// ----- Valeurs calculées à partir des compteurs -----

// Formations non archivées
const activeTrainings = computed(() => kpi.value.publishedTrainings + kpi.value.draftTrainings)

// Formateurs actifs
const activeTrainers = computed(() => kpi.value.activeInternalTrainers + kpi.value.activeExternalTrainers)

// Pourcentage d'une valeur par rapport à un total (0 si le total est nul)
const percent = (value, total) => (total > 0 ? Math.round((value / total) * 100) : 0)

// Formations par statut (barres)
const statusBreakdown = computed(() => {
  const total = activeTrainings.value + kpi.value.archivedTrainings
  return [
    { label: 'Published', count: kpi.value.publishedTrainings, percent: percent(kpi.value.publishedTrainings, total), color: 'bg-primary' },
    { label: 'Draft', count: kpi.value.draftTrainings, percent: percent(kpi.value.draftTrainings, total), color: 'bg-gold' },
    { label: 'Archived', count: kpi.value.archivedTrainings, percent: percent(kpi.value.archivedTrainings, total), color: 'bg-coral' }
  ]
})

// Formations par catégorie (barres, par rapport aux formations non archivées)
const categoryBreakdown = computed(() =>
  dashboard.value.trainingsByCategory.map(row => ({
    label: row.label,
    count: row.count,
    percent: percent(row.count, activeTrainings.value)
  }))
)

// Top formateurs : la barre la plus longue = le formateur le plus chargé
const topTrainers = computed(() => {
  const rows = dashboard.value.topTrainers
  const maxTotal = rows.length > 0 ? rows[0].totalCount : 1
  return rows.map(row => ({ ...row, percent: percent(row.totalCount, maxTotal) }))
})

// Nom d'une session calculé à partir de sa date de début
const batchLabel = (session) => `Batch ${session.startDate}`

// Couleur du badge de statut d'une formation
const trainingStatusClass = (code) => ({
  'bg-primary/10 text-primary': code === 'PUBLISHED',
  'bg-gold/15 text-gold-dark': code === 'DRAFT',
  'bg-coral/10 text-coral': code === 'ARCHIVED'
})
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
            Admin Dashboard
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/60">
            Overview of formations, trainers, companies and scheduled sessions
          </p>
        </div>
      </div>
    </header>

    <main class="p-6 sm:p-10 space-y-8 max-w-7xl w-full mx-auto">

      <div v-if="loading" class="p-12 text-center text-ink/40 text-sm bg-white rounded-xl border border-mist">
        Loading...
      </div>

      <div v-else-if="errorMessage" class="bg-coral/10 border border-coral/30 text-coral text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>

      <template v-else>

        <!-- KPI -->
        <div class="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-5">
          <div class="bg-white p-5 rounded-xl border border-mist shadow-xs">
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Formations</p>
            <p class="text-2xl font-extrabold text-primary-dark mt-1">{{ activeTrainings }}</p>
            <p class="text-[10px] text-ink/50 mt-1">{{ kpi.publishedTrainings }} published · {{ kpi.draftTrainings }} draft</p>
          </div>
          <div class="bg-white p-5 rounded-xl border border-mist shadow-xs">
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Trainers</p>
            <p class="text-2xl font-extrabold text-primary mt-1">{{ activeTrainers }}</p>
            <p class="text-[10px] text-ink/50 mt-1">{{ kpi.activeInternalTrainers }} internal · {{ kpi.activeExternalTrainers }} external</p>
          </div>
          <div class="bg-white p-5 rounded-xl border border-mist shadow-xs">
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Companies</p>
            <p class="text-2xl font-extrabold text-gold mt-1">{{ kpi.totalCompanies }}</p>
            <p class="text-[10px] text-ink/50 mt-1">{{ kpi.activeCompanies }} active</p>
          </div>
          <div class="bg-white p-5 rounded-xl border border-mist shadow-xs">
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Sessions</p>
            <p class="text-2xl font-extrabold text-coral mt-1">{{ kpi.activeSessions }}</p>
            <p class="text-[10px] text-ink/50 mt-1">{{ kpi.sessionsWithoutTrainer }} without trainer</p>
          </div>
          <div class="bg-white p-5 rounded-xl border border-mist shadow-xs col-span-2 sm:col-span-1">
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Learning Paths</p>
            <p class="text-2xl font-extrabold text-primary-dark mt-1">{{ kpi.activeLearningPaths }}</p>
            <p class="text-[10px] text-ink/50 mt-1">{{ kpi.coveredTrainings }} formations covered</p>
          </div>
        </div>

        <!-- ALERTE : sessions sans formateur -->
        <div v-if="kpi.sessionsWithoutTrainer > 0" class="bg-coral/10 border border-coral/30 rounded-xl p-5">
          <p class="text-xs font-bold text-coral uppercase tracking-wider mb-2">⚠️ Sessions without a trainer ({{ kpi.sessionsWithoutTrainer }})</p>
          <p class="text-[11px] text-coral/80 mb-3">These scheduled batches still need at least one trainer assigned.</p>
          <div class="space-y-1.5">
            <RouterLink
              v-for="s in dashboard.sessionsWithoutTrainer"
              :key="s.id"
              to="/sessions"
              class="block w-full text-left bg-white text-xs px-2.5 py-1.5 rounded border border-mist hover:bg-cream cursor-pointer"
            >
              <span class="font-semibold text-primary-dark">{{ batchLabel(s) }}</span>
              <span class="text-ink/50"> · {{ s.trainingTitle }}</span>
            </RouterLink>
          </div>
        </div>

        <!-- RÉPARTITIONS -->
        <div class="grid grid-cols-1 lg:grid-cols-2 gap-5">

          <!-- Par statut -->
          <div class="bg-white rounded-xl border border-mist shadow-xs p-6 space-y-3">
            <p class="text-xs font-bold text-primary-dark uppercase tracking-wider">Formations by Status</p>
            <div v-for="row in statusBreakdown" :key="row.label" class="space-y-1">
              <div class="flex items-center justify-between text-[11px] font-semibold text-ink/70">
                <span>{{ row.label }}</span>
                <span>{{ row.count }}</span>
              </div>
              <div class="h-2 bg-cream rounded-full overflow-hidden">
                <div class="h-full rounded-full" :class="row.color" :style="{ width: row.percent + '%' }"></div>
              </div>
            </div>
          </div>

          <!-- Par catégorie -->
          <div class="bg-white rounded-xl border border-mist shadow-xs p-6 space-y-3">
            <p class="text-xs font-bold text-primary-dark uppercase tracking-wider">Formations by Category</p>
            <div v-if="categoryBreakdown.length === 0" class="text-xs text-ink/40 italic">No formation yet.</div>
            <div v-for="row in categoryBreakdown" :key="row.label" class="space-y-1">
              <div class="flex items-center justify-between text-[11px] font-semibold text-ink/70">
                <span>{{ row.label }}</span>
                <span>{{ row.count }}</span>
              </div>
              <div class="h-2 bg-cream rounded-full overflow-hidden">
                <div class="h-full rounded-full bg-primary" :style="{ width: row.percent + '%' }"></div>
              </div>
            </div>
          </div>
        </div>

        <!-- Top formateurs -->
        <div class="bg-white rounded-xl border border-mist shadow-xs p-6 space-y-3">
          <p class="text-xs font-bold text-primary-dark uppercase tracking-wider">Top Trainers by Workload</p>
          <p class="text-[10px] text-ink/50 -mt-2">Number of formations and (non-cancelled) sessions each active trainer is assigned to</p>
          <div v-if="topTrainers.length === 0" class="text-xs text-ink/40 italic">No trainer assignment yet.</div>
          <div v-for="row in topTrainers" :key="row.trainerId" class="flex items-center gap-3">
            <div class="w-8 h-8 rounded-full bg-primary-dark/10 text-primary-dark font-bold flex items-center justify-center text-[10px] flex-shrink-0">
              {{ row.firstName.charAt(0) }}{{ row.lastName.charAt(0) }}
            </div>
            <div class="flex-1 min-w-0">
              <p class="text-xs font-semibold text-primary-dark truncate">{{ row.firstName }} {{ row.lastName }}</p>
              <div class="h-1.5 bg-cream rounded-full overflow-hidden mt-1">
                <div class="h-full rounded-full bg-primary" :style="{ width: row.percent + '%' }"></div>
              </div>
            </div>
            <span class="text-[11px] font-bold text-ink/60 flex-shrink-0">
              {{ row.trainingCount }} formation(s) · {{ row.sessionCount }} session(s)
            </span>
          </div>
        </div>

        <!-- LISTES -->
        <div class="grid grid-cols-1 lg:grid-cols-2 gap-5">

          <!-- Prochaines sessions -->
          <div class="bg-white rounded-xl border border-mist shadow-xs p-6 space-y-3">
            <p class="text-xs font-bold text-primary-dark uppercase tracking-wider">Upcoming Sessions</p>
            <div v-if="dashboard.upcomingSessions.length === 0" class="text-xs text-ink/40 italic">No upcoming session scheduled.</div>
            <RouterLink
              v-for="s in dashboard.upcomingSessions"
              :key="s.id"
              :to="`/formations/${s.trainingId}`"
              class="w-full text-left flex items-center justify-between border border-mist rounded-lg px-3 py-2.5 hover:bg-cream transition-colors cursor-pointer"
            >
              <div class="min-w-0">
                <p class="text-xs font-semibold text-primary-dark truncate">{{ batchLabel(s) }}</p>
                <p class="text-[10px] text-ink/50 truncate">{{ s.trainingTitle }} · {{ s.deliveryModeLabel }}</p>
              </div>
              <span class="text-[10px] font-bold text-ink/50 flex-shrink-0 ml-2">{{ s.startDate }}</span>
            </RouterLink>
          </div>

          <!-- Formations récentes -->
          <div class="bg-white rounded-xl border border-mist shadow-xs p-6 space-y-3">
            <p class="text-xs font-bold text-primary-dark uppercase tracking-wider">Recently Added Formations</p>
            <div v-if="dashboard.recentTrainings.length === 0" class="text-xs text-ink/40 italic">No formation yet.</div>
            <RouterLink
              v-for="f in dashboard.recentTrainings"
              :key="f.id"
              :to="`/formations/${f.id}`"
              class="w-full text-left flex items-center justify-between border border-mist rounded-lg px-3 py-2.5 hover:bg-cream transition-colors cursor-pointer"
            >
              <div class="min-w-0">
                <p class="text-xs font-semibold text-primary-dark truncate">{{ f.title }}</p>
                <p class="text-[10px] text-ink/50 truncate">{{ f.categoryLabel }}</p>
              </div>
              <span
                :class="trainingStatusClass(f.statusCode)"
                class="px-2 py-0.5 rounded-full text-[9px] font-bold uppercase tracking-wider flex-shrink-0 ml-2"
              >
                {{ f.statusCode }}
              </span>
            </RouterLink>
          </div>
        </div>

      </template>
    </main>
  </MainLayout>
</template>