<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <!-- Top Bar -->
    <header class="h-28 bg-white border-b border-[#E7ECE8] px-6 sm:px-12 flex items-center justify-between sticky top-0 z-10 shadow-xs">
      <div class="flex items-center gap-4">
        <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-[#252A29] hover:bg-[#F8F6F0]">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>
        <div class="space-y-0.5">
          <h1 class="text-base sm:text-lg font-bold text-[#073F3B] uppercase tracking-wider leading-tight">
            Admin Dashboard
          </h1>
          <p class="hidden sm:block text-xs font-normal text-[#252A29]/60">
            Overview of formations, trainers, companies and scheduled sessions
          </p>
        </div>
      </div>
    </header>

    <main class="p-6 sm:p-10 space-y-8 max-w-7xl w-full mx-auto">

      <!-- TOP KPI ROW -->
      <div class="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-5">
        <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs">
          <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Formations</p>
          <p class="text-2xl font-extrabold text-[#073F3B] mt-1">{{ formationsStore.formations.length }}</p>
          <p class="text-[10px] text-[#252A29]/50 mt-1">{{ publishedCount }} published · {{ draftCount }} draft</p>
        </div>
        <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs">
          <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Trainers</p>
          <p class="text-2xl font-extrabold text-[#16756F] mt-1">{{ trainersStore.trainers.length }}</p>
          <p class="text-[10px] text-[#252A29]/50 mt-1">{{ internalCount }} internal · {{ externalCount }} external</p>
        </div>
        <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs">
          <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Companies</p>
          <p class="text-2xl font-extrabold text-[#D6A33A] mt-1">{{ companiesStore.companies.length }}</p>
          <p class="text-[10px] text-[#252A29]/50 mt-1">{{ activeCompaniesCount }} active</p>
        </div>
        <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs">
          <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Sessions</p>
          <p class="text-2xl font-extrabold text-[#D9684A] mt-1">{{ allSessions.length }}</p>
          <p class="text-[10px] text-[#252A29]/50 mt-1">{{ sessionsWithoutTrainer.length }} without trainer</p>
        </div>
        <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs col-span-2 sm:col-span-1">
          <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Learning Paths</p>
          <p class="text-2xl font-extrabold text-[#073F3B] mt-1">{{ learningPathsStore.learningPaths.length }}</p>
          <p class="text-[10px] text-[#252A29]/50 mt-1">{{ coveredFormationsCount }} formations covered</p>
        </div>
      </div>

      <!-- ALERTS / ACTIONABLE ITEMS -->
      <div v-if="sessionsWithoutTrainer.length" class="grid grid-cols-1 gap-5">
        <div class="bg-[#D9684A]/10 border border-[#D9684A]/30 rounded-xl p-5">
          <p class="text-xs font-bold text-[#D9684A] uppercase tracking-wider mb-2">⚠️ Sessions without a trainer ({{ sessionsWithoutTrainer.length }})</p>
          <p class="text-[11px] text-[#D9684A]/80 mb-3">These scheduled batches still need at least one trainer assigned.</p>
          <div class="space-y-1.5">
            <RouterLink
              v-for="s in sessionsWithoutTrainer.slice(0, 4)"
              :key="s.uid"
              :to="`/formations/${s.formationId}`"
              class="block w-full text-left bg-white text-xs px-2.5 py-1.5 rounded border border-[#E7ECE8] hover:bg-[#F8F6F0] cursor-pointer"
            >
              <span class="font-semibold text-[#073F3B]">{{ s.label }}</span>
              <span class="text-[#252A29]/50"> · {{ s.formationTitle }}</span>
            </RouterLink>
          </div>
        </div>
      </div>

      <!-- BREAKDOWNS -->
      <div class="grid grid-cols-1 lg:grid-cols-2 gap-5">

        <!-- Formations by status -->
        <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-6 space-y-3">
          <p class="text-xs font-bold text-[#073F3B] uppercase tracking-wider">Formations by Status</p>
          <div v-for="row in statusBreakdown" :key="row.label" class="space-y-1">
            <div class="flex items-center justify-between text-[11px] font-semibold text-[#252A29]/70">
              <span>{{ row.label }}</span>
              <span>{{ row.count }}</span>
            </div>
            <div class="h-2 bg-[#F8F6F0] rounded-full overflow-hidden">
              <div class="h-full rounded-full" :class="row.color" :style="{ width: row.percent + '%' }"></div>
            </div>
          </div>
        </div>

        <!-- Formations by category -->
        <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-6 space-y-3">
          <p class="text-xs font-bold text-[#073F3B] uppercase tracking-wider">Formations by Category</p>
          <div v-if="categoryBreakdown.length === 0" class="text-xs text-[#252A29]/40 italic">No formation yet.</div>
          <div v-for="row in categoryBreakdown" :key="row.label" class="space-y-1">
            <div class="flex items-center justify-between text-[11px] font-semibold text-[#252A29]/70">
              <span>{{ row.label }}</span>
              <span>{{ row.count }}</span>
            </div>
            <div class="h-2 bg-[#F8F6F0] rounded-full overflow-hidden">
              <div class="h-full rounded-full bg-[#16756F]" :style="{ width: row.percent + '%' }"></div>
            </div>
          </div>
        </div>
      </div>

      <!-- Top trainers by workload -->
      <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-6 space-y-3">
        <p class="text-xs font-bold text-[#073F3B] uppercase tracking-wider">Top Trainers by Workload</p>
        <p class="text-[10px] text-[#252A29]/50 -mt-2">Number of formations and sessions each trainer is currently assigned to</p>
        <div v-if="topTrainersByWorkload.length === 0" class="text-xs text-[#252A29]/40 italic">No trainer assignment yet.</div>
        <div v-for="row in topTrainersByWorkload" :key="row.trainer.id" class="flex items-center gap-3">
          <div class="w-8 h-8 rounded-full bg-[#073F3B]/10 text-[#073F3B] font-bold flex items-center justify-center text-[10px] flex-shrink-0">
            {{ row.trainer.firstName.charAt(0) }}{{ row.trainer.lastName.charAt(0) }}
          </div>
          <div class="flex-1 min-w-0">
            <p class="text-xs font-semibold text-[#073F3B] truncate">{{ row.trainer.firstName }} {{ row.trainer.lastName }}</p>
            <div class="h-1.5 bg-[#F8F6F0] rounded-full overflow-hidden mt-1">
              <div class="h-full rounded-full bg-[#16756F]" :style="{ width: row.percent + '%' }"></div>
            </div>
          </div>
          <span class="text-[11px] font-bold text-[#252A29]/60 flex-shrink-0">
            {{ row.formationsCount }} formation(s) · {{ row.sessionsCount }} session(s)
          </span>
        </div>
      </div>

      <!-- LISTS -->
      <div class="grid grid-cols-1 lg:grid-cols-2 gap-5">

        <!-- Upcoming sessions -->
        <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-6 space-y-3">
          <p class="text-xs font-bold text-[#073F3B] uppercase tracking-wider">Upcoming Sessions</p>
          <div v-if="upcomingSessions.length === 0" class="text-xs text-[#252A29]/40 italic">No upcoming session scheduled.</div>
          <RouterLink
            v-for="s in upcomingSessions"
            :key="s.uid"
            :to="`/formations/${s.formationId}`"
            class="w-full text-left flex items-center justify-between border border-[#E7ECE8] rounded-lg px-3 py-2.5 hover:bg-[#F8F6F0] transition-colors cursor-pointer"
          >
            <div class="min-w-0">
              <p class="text-xs font-semibold text-[#073F3B] truncate">{{ s.label }}</p>
              <p class="text-[10px] text-[#252A29]/50 truncate">{{ s.formationTitle }}</p>
            </div>
            <span class="text-[10px] font-bold text-[#252A29]/50 flex-shrink-0 ml-2">{{ s.startDate }}</span>
          </RouterLink>
        </div>

        <!-- Recently added formations -->
        <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-6 space-y-3">
          <p class="text-xs font-bold text-[#073F3B] uppercase tracking-wider">Recently Added Formations</p>
          <div v-if="recentFormations.length === 0" class="text-xs text-[#252A29]/40 italic">No formation yet.</div>
          <RouterLink
            v-for="f in recentFormations"
            :key="f.id"
            :to="`/formations/${f.id}`"
            class="w-full text-left flex items-center justify-between border border-[#E7ECE8] rounded-lg px-3 py-2.5 hover:bg-[#F8F6F0] transition-colors cursor-pointer"
          >
            <div class="min-w-0">
              <p class="text-xs font-semibold text-[#073F3B] truncate">{{ f.title }}</p>
              <p class="text-[10px] text-[#252A29]/50 truncate">{{ f.category }}</p>
            </div>
            <span
              :class="{
                'bg-[#16756F]/10 text-[#16756F]': f.status === 'PUBLISHED',
                'bg-[#D6A33A]/15 text-[#9E731C]': f.status === 'DRAFT',
                'bg-[#D9684A]/10 text-[#D9684A]': f.status === 'ARCHIVED'
              }"
              class="px-2 py-0.5 rounded-full text-[9px] font-bold uppercase tracking-wider flex-shrink-0 ml-2"
            >
              {{ f.status }}
            </span>
          </RouterLink>
        </div>
      </div>

    </main>
  </MainLayout>
</template>

<script setup>
import { computed } from 'vue'
import MainLayout from '../layouts/MainLayout.vue'
import { useFormationsStore } from '../stores/formations'
import { useTrainersStore } from '../stores/trainers'
import { useCompaniesStore } from '../stores/companies'
import { useLearningPathsStore } from '../stores/learningPaths'

const formationsStore = useFormationsStore()
const trainersStore = useTrainersStore()
const companiesStore = useCompaniesStore()
const learningPathsStore = useLearningPathsStore()

// --- Formations ---
const publishedCount = computed(() => formationsStore.formations.filter(f => f.status === 'PUBLISHED').length)
const draftCount = computed(() => formationsStore.formations.filter(f => f.status === 'DRAFT').length)
const archivedCount = computed(() => formationsStore.formations.filter(f => f.status === 'ARCHIVED').length)

const statusBreakdown = computed(() => {
  const total = formationsStore.formations.length || 1
  return [
    { label: 'Published', count: publishedCount.value, percent: Math.round((publishedCount.value / total) * 100), color: 'bg-[#16756F]' },
    { label: 'Draft', count: draftCount.value, percent: Math.round((draftCount.value / total) * 100), color: 'bg-[#D6A33A]' },
    { label: 'Archived', count: archivedCount.value, percent: Math.round((archivedCount.value / total) * 100), color: 'bg-[#D9684A]' }
  ]
})

const categoryBreakdown = computed(() => {
  const counts = {}
  formationsStore.formations.forEach(f => {
    if (!f.category) return
    counts[f.category] = (counts[f.category] || 0) + 1
  })
  const total = formationsStore.formations.length || 1
  return Object.entries(counts)
    .map(([label, count]) => ({ label, count, percent: Math.round((count / total) * 100) }))
    .sort((a, b) => b.count - a.count)
})

const recentFormations = computed(() => formationsStore.formations.slice(0, 5))

// --- Trainers ---
const internalCount = computed(() => trainersStore.trainers.filter(t => t.trainerTypeCode === 'INTERNAL').length)
const externalCount = computed(() => trainersStore.trainers.filter(t => t.trainerTypeCode === 'EXTERNAL').length)

// Nombre de formations / sessions assignées par formateur
const trainerFormationsCount = (trainerId) => formationsStore.formations.filter(f => (f.assignedTrainerIds || []).includes(trainerId)).length
const trainerSessionsCount = (trainerId) => allSessions.value.filter(s => (s.assignedTrainerIds || []).includes(trainerId)).length

const topTrainersByWorkload = computed(() => {
  const rows = trainersStore.trainers
    .map(trainer => {
      const formationsCount = trainerFormationsCount(trainer.id)
      const sessionsCount = trainerSessionsCount(trainer.id)
      return { trainer, formationsCount, sessionsCount, total: formationsCount + sessionsCount }
    })
    .filter(row => row.total > 0)
    .sort((a, b) => b.total - a.total)
    .slice(0, 5)

  const maxTotal = Math.max(...rows.map(r => r.total), 1)
  return rows.map(row => ({ ...row, percent: Math.round((row.total / maxTotal) * 100) }))
})

// --- Companies ---
const activeCompaniesCount = computed(() => companiesStore.companies.filter(c => c.isActive).length)

// --- Sessions (aplaties depuis toutes les formations) ---
const allSessions = computed(() => {
  return formationsStore.formations.flatMap(f =>
    (f.sessions || []).map(session => ({
      ...session,
      uid: `${f.id}-${session.id}`,
      formationId: f.id,
      formationTitle: f.title
    }))
  )
})

const sessionsWithoutTrainer = computed(() => allSessions.value.filter(s => (s.assignedTrainerIds || []).length === 0))

const todayStr = new Date().toISOString().slice(0, 10)
const upcomingSessions = computed(() =>
  allSessions.value
    .filter(s => s.startDate && s.startDate >= todayStr)
    .sort((a, b) => a.startDate.localeCompare(b.startDate))
    .slice(0, 5)
)

// --- Learning Paths ---
const coveredFormationsCount = computed(() => {
  const ids = new Set()
  learningPathsStore.learningPaths.forEach(p => p.sections.forEach(s => s.formationIds.forEach(id => ids.add(id))))
  return ids.size
})
</script>
