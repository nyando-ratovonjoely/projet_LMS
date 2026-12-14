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

// Top 3 des formateurs : la barre la plus longue = le formateur le plus chargé
const topTrainers = computed(() => {
  const rows = dashboard.value.topTrainers.slice(0, 3)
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
    <header class="bg-gradient-to-r from-white via-white to-cream border-b border-mist sticky top-0 z-10 shadow-xs">
      <div class="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 min-h-[4.5rem] py-3 flex flex-wrap items-center justify-between gap-x-4 gap-y-3">
      <div class="flex items-center gap-4">
        <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink hover:bg-cream">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>
        <!-- Icône de la section (même icône que dans le menu) -->
        <div class="hidden sm:flex text-primary flex-shrink-0">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2V6zM14 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2V6zM4 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2v-2zM14 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2v-2z"/></svg>
        </div>
        <div class="space-y-0.5">
          <h1 class="text-xl font-bold tracking-tight text-ink leading-tight">
            Dashboard
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/50">
            Key figures, alerts and upcoming sessions
          </p>
        </div>
      </div>
      </div>
    </header>

    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-6">

      <div v-if="loading" class="p-12 text-center text-ink/40 text-sm bg-white rounded-lg border border-mist">
        Loading...
      </div>

      <div v-else-if="errorMessage" class="sticky top-[calc(4.5rem+1px)] z-[5] bg-white border border-coral/40 border-l-4 border-l-coral text-coral shadow-sm text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>

      <template v-else>

        <!-- KPI -->
        <div class="grid grid-cols-1 sm:grid-cols-3 lg:grid-cols-5 gap-5">
          <div class="bg-white p-5 rounded-lg border border-mist shadow-xs">
            <p class="text-xs font-semibold text-ink/50">Trainings</p>
            <p class="text-2xl font-semibold text-ink mt-1">{{ activeTrainings }}</p>
            <p class="text-[11px] text-ink/50 mt-1">{{ kpi.publishedTrainings }} published · {{ kpi.draftTrainings }} draft</p>
          </div>
          <div class="bg-white p-5 rounded-lg border border-mist shadow-xs">
            <p class="text-xs font-semibold text-ink/50">Trainers</p>
            <p class="text-2xl font-semibold text-ink mt-1">{{ activeTrainers }}</p>
            <p class="text-[11px] text-ink/50 mt-1">{{ kpi.activeInternalTrainers }} internal · {{ kpi.activeExternalTrainers }} external</p>
          </div>
          <div class="bg-white p-5 rounded-lg border border-mist shadow-xs">
            <p class="text-xs font-semibold text-ink/50">Companies</p>
            <p class="text-2xl font-semibold text-ink mt-1">{{ kpi.totalCompanies }}</p>
            <p class="text-[11px] text-ink/50 mt-1">{{ kpi.activeCompanies }} active</p>
          </div>
          <div class="bg-white p-5 rounded-lg border border-mist shadow-xs">
            <p class="text-xs font-semibold text-ink/50">Sessions</p>
            <p class="text-2xl font-semibold text-ink mt-1">{{ kpi.activeSessions }}</p>
            <p class="text-[11px] text-ink/50 mt-1">{{ kpi.sessionsWithoutTrainer }} without trainer</p>
          </div>
          <div class="bg-white p-5 rounded-lg border border-mist shadow-xs">
            <p class="text-xs font-semibold text-ink/50">Learning paths</p>
            <p class="text-2xl font-semibold text-ink mt-1">{{ kpi.activeLearningPaths }}</p>
            <p class="text-[11px] text-ink/50 mt-1">{{ kpi.coveredTrainings }} {{ kpi.coveredTrainings === 1 ? 'training' : 'trainings' }} covered</p>
          </div>
        </div>

        <!-- ALERTE : sessions sans formateur -->
        <div v-if="kpi.sessionsWithoutTrainer > 0" class="bg-coral/10 border border-coral/30 rounded-lg p-5">
          <p class="text-xs font-semibold text-coral mb-2 flex items-center gap-1.5"><svg class="w-4 h-4 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z"/></svg> Sessions without a trainer ({{ kpi.sessionsWithoutTrainer }})</p>
          <div class="space-y-1.5">
            <RouterLink
              v-for="s in dashboard.sessionsWithoutTrainer"
              :key="s.id"
              to="/sessions"
              class="block w-full text-left bg-white text-xs px-2.5 py-1.5 rounded-md border border-mist hover:bg-cream cursor-pointer"
            >
              <span class="font-semibold text-primary-dark">{{ batchLabel(s) }}</span>
              <span class="text-ink/50"> · {{ s.trainingTitle }}</span>
            </RouterLink>
          </div>
        </div>

        <!-- RÉPARTITIONS -->
        <div class="grid grid-cols-1 lg:grid-cols-2 gap-5">

          <!-- Par statut -->
          <div class="bg-white rounded-lg border border-mist shadow-xs p-6 space-y-3">
            <p class="text-xs font-semibold text-primary-dark">Trainings by status</p>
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
          <div class="bg-white rounded-lg border border-mist shadow-xs p-6 space-y-3">
            <p class="text-xs font-semibold text-primary-dark">Trainings by category</p>
            <div v-if="categoryBreakdown.length === 0" class="text-xs text-ink/40 italic">No training yet.</div>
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
        <div class="bg-white rounded-lg border border-mist shadow-xs p-6 space-y-3">
          <p class="text-xs font-semibold text-primary-dark">Top trainers by workload</p>
          <div v-if="topTrainers.length === 0" class="text-xs text-ink/40 italic">No trainer assignment yet.</div>

          <!-- Légende des deux barres -->
          <div v-else class="flex items-center gap-4 text-[11px] font-semibold text-ink/60">
            <span class="flex items-center gap-1.5"><span class="w-2.5 h-2.5 rounded-sm bg-primary"></span>Trainings</span>
            <span class="flex items-center gap-1.5"><span class="w-2.5 h-2.5 rounded-sm bg-gold"></span>Sessions</span>
          </div>

          <!-- Deux barres par formateur. row.percent (déjà calculé) = sa charge totale par rapport au plus chargé ;
               on la partage entre formations et sessions, donc les barres restent proportionnelles au maximum -->
          <div v-for="row in topTrainers" :key="row.trainerId" class="flex items-center gap-3">
            <div class="w-8 h-8 rounded-full bg-primary-dark/10 text-primary-dark font-bold flex items-center justify-center text-[11px] flex-shrink-0">
              {{ row.firstName.charAt(0) }}{{ row.lastName.charAt(0) }}
            </div>
            <div class="flex-1 min-w-0 space-y-1">
              <p class="text-xs font-semibold text-primary-dark truncate" :title="`${row.firstName} ${row.lastName}`">{{ row.firstName }} {{ row.lastName }}</p>
              <div class="flex items-center gap-2">
                <div class="flex-1 h-1.5 bg-cream rounded-full overflow-hidden">
                  <div class="h-full rounded-full bg-primary" :style="{ width: (row.totalCount ? row.percent * row.trainingCount / row.totalCount : 0) + '%' }"></div>
                </div>
                <span class="w-6 text-right text-[11px] font-bold text-primary">{{ row.trainingCount }}</span>
              </div>
              <div class="flex items-center gap-2">
                <div class="flex-1 h-1.5 bg-cream rounded-full overflow-hidden">
                  <div class="h-full rounded-full bg-gold" :style="{ width: (row.totalCount ? row.percent * row.sessionCount / row.totalCount : 0) + '%' }"></div>
                </div>
                <span class="w-6 text-right text-[11px] font-bold text-gold-dark">{{ row.sessionCount }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- LISTES -->
        <div class="grid grid-cols-1 lg:grid-cols-2 gap-5">

          <!-- Prochaines sessions -->
          <div class="bg-white rounded-lg border border-mist shadow-xs p-6 space-y-3">
            <p class="text-xs font-semibold text-primary-dark">Upcoming sessions</p>
            <div v-if="dashboard.upcomingSessions.length === 0" class="text-xs text-ink/40 italic">No upcoming session scheduled.</div>
            <RouterLink
              v-for="s in dashboard.upcomingSessions"
              :key="s.id"
              :to="`/formations/${s.trainingId}`"
              class="w-full text-left flex items-center justify-between border border-mist rounded-lg px-3 py-2.5 hover:bg-cream transition-colors cursor-pointer"
            >
              <div class="min-w-0">
                <p class="text-xs font-semibold text-primary-dark truncate" :title="batchLabel(s)">{{ batchLabel(s) }}</p>
                <p class="text-[11px] text-ink/50 truncate" :title="`${s.trainingTitle} · ${s.deliveryModeLabel}`">{{ s.trainingTitle }} · {{ s.deliveryModeLabel }}</p>
              </div>
              <span class="text-[11px] font-bold text-ink/50 flex-shrink-0 ml-2">{{ s.startDate }}</span>
            </RouterLink>
          </div>

          <!-- Formations récentes -->
          <div class="bg-white rounded-lg border border-mist shadow-xs p-6 space-y-3">
            <p class="text-xs font-semibold text-primary-dark">Recently added trainings</p>
            <div v-if="dashboard.recentTrainings.length === 0" class="text-xs text-ink/40 italic">No training yet.</div>
            <RouterLink
              v-for="f in dashboard.recentTrainings"
              :key="f.id"
              :to="`/formations/${f.id}`"
              class="w-full text-left flex items-center justify-between border border-mist rounded-lg px-3 py-2.5 hover:bg-cream transition-colors cursor-pointer"
            >
              <div class="min-w-0">
                <p class="text-xs font-semibold text-primary-dark truncate" :title="f.title">{{ f.title }}</p>
                <p class="text-[11px] text-ink/50 truncate" :title="f.categoryLabel">{{ f.categoryLabel }}</p>
              </div>
              <span class="inline-flex items-center gap-1.5 text-xs text-ink/60 flex-shrink-0 ml-2">
                <span class="w-1.5 h-1.5 rounded-full" :class="{ 'bg-primary': f.statusCode === 'PUBLISHED', 'bg-gold': f.statusCode === 'DRAFT', 'bg-ink/30': f.statusCode === 'ARCHIVED' }"></span>{{ f.statusLabel }}
              </span>
            </RouterLink>
          </div>
        </div>

      </template>
    </main>
  </MainLayout>
</template>