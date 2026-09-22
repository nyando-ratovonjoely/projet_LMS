<template>
  <div class="flex h-screen bg-[#F8F6F0] font-sans text-[#252A29] antialiased overflow-hidden">

    <!-- Sidebar -->
    <Sidebar
      :is-collapsed="isCollapsed"
      :is-mobile-menu-open="isMobileMenuOpen"
      :current-view="currentView"
      @toggle-collapse="isCollapsed = !isCollapsed"
      @close-mobile-menu="isMobileMenuOpen = false"
      @navigate="$emit('navigate', $event)"
    />

    <!-- Main Workspace -->
    <div class="flex-1 flex flex-col min-w-0 overflow-y-auto">

      <!-- Top Bar -->
      <header class="h-28 bg-white border-b border-[#E7ECE8] px-6 sm:px-12 flex items-center justify-between sticky top-0 z-10 shadow-xs">
        <div class="flex items-center gap-4">
          <button @click="isMobileMenuOpen = true" class="lg:hidden p-2 rounded-lg text-[#252A29] hover:bg-[#F8F6F0]">
            <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
          </button>

          <div class="space-y-0.5">
            <h1 class="text-base sm:text-lg font-bold text-[#073F3B] uppercase tracking-wider leading-tight">
              All Sessions
            </h1>
            <p class="hidden sm:block text-xs font-normal text-[#252A29]/60">
              Browse every scheduled training session (batch) across all formations
            </p>
          </div>
        </div>

        <button
          @click="$emit('navigate', 'session-form')"
          class="bg-[#16756F] hover:bg-[#073F3B] text-white px-4 py-2.5 rounded-lg text-xs font-semibold shadow-xs flex items-center gap-2 transition-all cursor-pointer"
        >
          <svg class="w-4 h-4 stroke-[2]" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
          <span class="hidden sm:inline">Create Session</span>
        </button>
      </header>

      <!-- Main Body -->
      <main class="p-6 sm:p-10 space-y-8 max-w-7xl w-full mx-auto">

        <!-- KPI Cards -->
        <div class="grid grid-cols-1 sm:grid-cols-3 gap-5">
          <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
            <div>
              <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Total Sessions</p>
              <p class="text-2xl font-extrabold text-[#073F3B] mt-1">{{ allSessions.length }}</p>
            </div>
            <div class="w-10 h-10 rounded-xl bg-[#073F3B]/10 text-[#073F3B] flex items-center justify-center font-bold text-xs">📅</div>
          </div>

          <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
            <div>
              <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Formations Covered</p>
              <p class="text-2xl font-extrabold text-[#16756F] mt-1">{{ formationsWithSessions.length }}</p>
            </div>
            <div class="w-10 h-10 rounded-xl bg-[#16756F]/10 text-[#16756F] flex items-center justify-center font-bold text-xs">📚</div>
          </div>

          <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
            <div>
              <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Without Trainer</p>
              <p class="text-2xl font-extrabold text-[#D6A33A] mt-1">{{ sessionsWithoutTrainer }}</p>
            </div>
            <div class="w-10 h-10 rounded-xl bg-[#D6A33A]/15 text-[#D6A33A] flex items-center justify-center font-bold text-xs">⚠️</div>
          </div>
        </div>

        <!-- Filter & Search Toolbar -->
        <div class="bg-white p-4 rounded-xl shadow-xs border border-[#E7ECE8] flex flex-col md:flex-row gap-3 items-stretch md:items-center justify-between">
          <div class="flex flex-col sm:flex-row gap-3 items-stretch sm:items-center flex-1">
            <div class="relative flex-1">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3.5 pointer-events-none text-[#252A29]/40">
                <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"/></svg>
              </span>
              <input
                v-model="searchQuery"
                type="text"
                placeholder="Search by formation title or batch label (no need to pick from a list)..."
                class="w-full pl-10 pr-4 py-2 border border-[#E7ECE8] rounded-lg text-xs text-[#252A29] focus:outline-none focus:ring-2 focus:ring-[#16756F]"
              />
            </div>

            <select v-model="selectedMode" class="border border-[#E7ECE8] rounded-lg px-3 py-2 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] cursor-pointer">
              <option value="ALL">All Modes</option>
              <option value="FACE_TO_FACE">Face-to-Face</option>
              <option value="VIRTUAL">Virtual</option>
              <option value="HYBRID">Hybrid</option>
              <option value="ELEARNING">E-Learning</option>
            </select>

            <div class="flex items-center gap-1.5">
              <label class="text-[10px] font-bold text-[#252A29]/50 uppercase whitespace-nowrap">From</label>
              <input v-model="dateFrom" type="date" class="border border-[#E7ECE8] rounded-lg px-2.5 py-2 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
            <div class="flex items-center gap-1.5">
              <label class="text-[10px] font-bold text-[#252A29]/50 uppercase whitespace-nowrap">To</label>
              <input v-model="dateTo" type="date" class="border border-[#E7ECE8] rounded-lg px-2.5 py-2 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>

            <button
              v-if="searchQuery || selectedMode !== 'ALL' || dateFrom || dateTo"
              @click="resetFilters"
              class="text-xs font-semibold text-[#D9684A] hover:underline px-2 py-1 cursor-pointer"
            >
              Reset
            </button>
          </div>
        </div>

        <!-- Sessions List (accordion cards) -->
        <div class="space-y-3">
          <div v-if="filteredSessions.length === 0" class="p-12 text-center text-[#252A29]/40 text-sm bg-white rounded-xl border border-[#E7ECE8]">
            No sessions match your filtering criteria.
          </div>

          <div v-for="session in filteredSessions" :key="session.uid" class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs overflow-hidden">
            <button
              type="button"
              @click="toggleSession(session.uid)"
              class="w-full flex items-center justify-between gap-3 px-5 py-4 text-left cursor-pointer hover:bg-[#F8F6F0]/50 transition-colors"
            >
              <div class="min-w-0">
                <div class="flex items-center gap-2 flex-wrap">
                  <p class="text-sm font-bold text-[#073F3B]">{{ session.label }}</p>
                  <button
                    @click.stop="$emit('view-formation', session.formation)"
                    class="text-[10px] font-semibold text-[#16756F] hover:underline"
                  >
                    {{ session.formationTitle }}
                  </button>
                </div>
                <p class="text-xs text-[#252A29]/50 mt-0.5">
                  {{ session.startDate }} → {{ session.endDate }} · {{ formatEnum(session.mode) }}
                  <span v-if="session.maxParticipants"> · Max {{ session.maxParticipants }}</span>
                </p>
              </div>
              <div class="flex items-center gap-3 flex-shrink-0">
                <span
                  :class="(session.assignedTrainerIds || []).length === 0 ? 'text-[#D6A33A]' : 'text-[#252A29]/50'"
                  class="text-[10px] font-bold uppercase"
                >
                  {{ (session.assignedTrainerIds || []).length }} trainer(s)
                </span>
                <svg :class="isSessionOpen(session.uid) ? 'rotate-180' : ''" class="w-3.5 h-3.5 text-[#252A29]/40 transition-transform" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
                </svg>
              </div>
            </button>

            <div v-if="isSessionOpen(session.uid)" class="px-5 pb-4 border-t border-[#E7ECE8]/60 pt-3 space-y-3">
              <div v-if="session.country || session.room" class="grid grid-cols-2 gap-4">
                <div>
                  <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider">Country</p>
                  <p class="text-xs font-semibold text-[#073F3B]">{{ session.country || '—' }}</p>
                </div>
                <div>
                  <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider">Room</p>
                  <p class="text-xs font-semibold text-[#073F3B]">{{ session.room || '—' }}</p>
                </div>
              </div>

              <div v-if="session.meetingLink">
                <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider">Meeting Link</p>
                <a :href="session.meetingLink" target="_blank" rel="noopener" class="text-xs font-medium text-[#16756F] hover:underline break-all">
                  {{ session.meetingLink }}
                </a>
              </div>

              <div>
                <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider">Assigned Trainers</p>
                <div v-if="sessionTrainerNames(session).length === 0" class="text-xs text-[#252A29]/40 italic">
                  No trainer assigned to this session yet.
                </div>
                <div v-else class="flex flex-wrap gap-1.5 mt-1">
                  <span v-for="name in sessionTrainerNames(session)" :key="name" class="bg-[#F8F6F0] text-[#073F3B] text-[10px] px-2 py-1 rounded border border-[#E7ECE8]">
                    {{ name }}
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>

      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import Sidebar from '../components/Sidebar.vue'

const props = defineProps({
  currentView: { type: String, default: 'session-list' },
  formations: { type: Array, required: true },
  trainers: { type: Array, required: true }
})

defineEmits(['navigate', 'view-formation'])

const isCollapsed = ref(false)
const isMobileMenuOpen = ref(false)

const formatEnum = (value) => {
  if (!value) return ''
  return value.charAt(0) + value.slice(1).toLowerCase().replace(/_/g, ' ')
}

// Aplatit les sessions de toutes les formations en une seule liste, avec le contexte de la formation
const allSessions = computed(() => {
  return props.formations.flatMap(f =>
    (f.sessions || []).map(session => ({
      ...session,
      uid: `${f.id}-${session.id}`,
      formationId: f.id,
      formationTitle: f.title,
      formation: f
    }))
  )
})

const formationsWithSessions = computed(() => {
  return props.formations.filter(f => (f.sessions || []).length > 0)
})

const sessionsWithoutTrainer = computed(() => {
  return allSessions.value.filter(s => (s.assignedTrainerIds || []).length === 0).length
})

// Filtres
const searchQuery = ref('')
const selectedMode = ref('ALL')
const dateFrom = ref('')
const dateTo = ref('')

const filteredSessions = computed(() => {
  return allSessions.value.filter(s => {
    const query = searchQuery.value.toLowerCase().trim()
    const matchesSearch = !query ||
      s.label.toLowerCase().includes(query) ||
      s.formationTitle.toLowerCase().includes(query)

    const matchesMode = selectedMode.value === 'ALL' || s.mode === selectedMode.value

    const matchesDateFrom = !dateFrom.value || (s.startDate && s.startDate >= dateFrom.value)
    const matchesDateTo = !dateTo.value || (s.startDate && s.startDate <= dateTo.value)

    return matchesSearch && matchesMode && matchesDateFrom && matchesDateTo
  })
})

const resetFilters = () => {
  searchQuery.value = ''
  selectedMode.value = 'ALL'
  dateFrom.value = ''
  dateTo.value = ''
}

// Accordéon : noms des formateurs assignés
const openSessionUids = ref(new Set())
const isSessionOpen = (uid) => openSessionUids.value.has(uid)
const toggleSession = (uid) => {
  const next = new Set(openSessionUids.value)
  if (next.has(uid)) next.delete(uid)
  else next.add(uid)
  openSessionUids.value = next
}
const sessionTrainerNames = (session) => {
  const ids = session.assignedTrainerIds || []
  return props.trainers.filter(t => ids.includes(t.id)).map(t => `${t.firstName} ${t.lastName}`)
}
</script>