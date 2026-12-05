<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import MainLayout from '../../layouts/MainLayout.vue'
import { showToast } from '../../components/Toast.vue'
import Pagination from '../../components/Pagination.vue'
import HistoryTimeline from '../../components/history/HistoryTimeline.vue'
import { getErrorMessage } from '../../services/api'
import { getReferences } from '../../services/referenceService'
import { getSessions, cancelSession, replanSession, exportSessions } from '../../services/sessionService'

// ----- Données venant de l'API -----
const sessions = ref([])
const deliveryModes = ref([])
const sessionStatuses = ref([])
const loading = ref(true)
const errorMessage = ref('')

onMounted(async () => {
  try {
    sessions.value = await getSessions()
    const references = await getReferences()
    deliveryModes.value = references.deliveryModes
    sessionStatuses.value = references.sessionStatuses
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
})

// Nom de session calculé à partir de la date de début (non enregistré)
const batchLabel = (session) => `Batch ${session.startDate}`

// Noms des formateurs : "Aina Rakoto|Hery Andria" → ["Aina Rakoto", "Hery Andria"]
const trainerNameList = (session) => (session.trainerNames ? session.trainerNames.split('|') : [])

// ----- KPI (les sessions annulées ne comptent pas) -----
const activeSessions = computed(() => sessions.value.filter(s => s.statusCode !== 'CANCELLED'))

// Nombre de formations différentes qui ont au moins une session
const formationsCovered = computed(() => {
  const ids = new Set()
  for (const session of activeSessions.value) ids.add(session.trainingId)
  return ids.size
})

const sessionsWithoutTrainer = computed(() => activeSessions.value.filter(s => s.trainerCount === 0).length)

// ----- Filtres -----
const searchQuery = ref('')
const selectedMode = ref('ALL')     // id du mode, ou 'ALL'
const selectedStatus = ref('ALL')   // code du statut, ou 'ALL'
const dateFrom = ref('')
const dateTo = ref('')

const filteredSessions = computed(() => {
  const query = searchQuery.value.toLowerCase().trim()
  return sessions.value.filter(s => {
    const matchesSearch = !query ||
      batchLabel(s).toLowerCase().includes(query) ||
      s.trainingTitle.toLowerCase().includes(query)
    const matchesMode = selectedMode.value === 'ALL' || s.deliveryModeId === selectedMode.value
    const matchesStatus = selectedStatus.value === 'ALL' || s.statusCode === selectedStatus.value
    // Les dates "AAAA-MM-JJ" se comparent directement comme du texte
    const matchesDateFrom = !dateFrom.value || s.startDate >= dateFrom.value
    const matchesDateTo = !dateTo.value || s.startDate <= dateTo.value
    return matchesSearch && matchesMode && matchesStatus && matchesDateFrom && matchesDateTo
  })
})

const hasActiveFilters = computed(() =>
  searchQuery.value || selectedMode.value !== 'ALL' || selectedStatus.value !== 'ALL' || dateFrom.value || dateTo.value
)

const resetFilters = () => {
  searchQuery.value = ''
  selectedMode.value = 'ALL'
  selectedStatus.value = 'ALL'
  dateFrom.value = ''
  dateTo.value = ''
}

// ----- Accordéon -----
const openIds = ref([])
const isSessionOpen = (id) => openIds.value.includes(id)
const toggleSession = (id) => {
  if (isSessionOpen(id)) {
    openIds.value = openIds.value.filter(openId => openId !== id)
  } else {
    openIds.value.push(id)
  }
}

// Couleur du badge selon le statut
const statusClass = (code) => ({
  'bg-gold/15 text-gold-dark border-gold/30': code === 'PLANNED',
  'bg-primary/10 text-primary border-primary/30': code === 'IN_PROGRESS',
  'bg-ink/10 text-ink/60 border-ink/20': code === 'COMPLETED',
  'bg-coral/10 text-coral border-coral/30': code === 'CANCELLED'
})

// ----- Annulation (motif saisi dans la carte) -----
const cancellingId = ref(null)   // session dont le champ "motif" est ouvert
const cancelReason = ref('')

const openCancel = (session) => {
  cancellingId.value = session.id
  cancelReason.value = ''
}

const closeCancel = () => {
  cancellingId.value = null
  cancelReason.value = ''
}

// Annule la session, puis recharge la liste
const confirmCancel = async (session) => {
  errorMessage.value = ''
  try {
    await cancelSession(session.id, cancelReason.value)
    sessions.value = await getSessions()
    closeCancel()
    showToast('Session cancelled.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

// Actions autorisées selon le statut
const canEdit = (session) => session.statusCode === 'PLANNED'
const canCancel = (session) => session.statusCode === 'PLANNED' || session.statusCode === 'IN_PROGRESS'

// Replanifier une session annulée, puis recharger la liste
const replan = async (session) => {
  errorMessage.value = ''
  try {
    await replanSession(session.id)
    sessions.value = await getSessions()
    showToast('Session replanned.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

const canReplan = (session) => session.statusCode === 'CANCELLED'

// ----- Historique simple (une session à la fois) -----
const historySessionId = ref(null)

const toggleHistory = (session) => {
  historySessionId.value = historySessionId.value === session.id ? null : session.id
}

// Libellés des champs enregistrés dans l'historique (méthode snapshot de TrainingSessionService)
const historyLabels = {
  trainingId: 'Training',
  startDate: 'Start date',
  endDate: 'End date',
  deliveryModeId: 'Delivery mode',
  maxParticipants: 'Max participants',
  meetingLink: 'Meeting link',
  countryId: 'Country',
  roomId: 'Room',
  trainerIds: 'Trainers'
}

// ----- Export Excel des sessions affichées (avec les filtres) -----
const exporting = ref(false)

// Nom du fichier avec la date locale du jour, ex : sessions-2026-10-23.xlsx
const exportFileName = () => {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `sessions-${now.getFullYear()}-${month}-${day}.xlsx`
}

// Texte d'aide du bouton
const exportTitle = computed(() => filteredSessions.value.length === 0
  ? 'No row to export'
  : `Exports the ${filteredSessions.value.length} rows currently displayed`)

// Télécharge le fichier : lien <a> temporaire vers le Blob reçu du backend.
// On envoie les ids de la liste affichée (même liste que le v-for), dans l'ordre de l'écran.
const exportToExcel = async () => {
  errorMessage.value = ''
  exporting.value = true
  try {
    const blob = await exportSessions(filteredSessions.value.map(s => s.id))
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
// ----- Pagination (dans le navigateur : on découpe la liste filtrée) -----
const PAGE_SIZE = 10
const currentPage = ref(1)

// Lignes de la page courante (les KPI et l'export utilisent toujours toute la liste filtrée)
const pagedSessions = computed(() =>
  filteredSessions.value.slice((currentPage.value - 1) * PAGE_SIZE, currentPage.value * PAGE_SIZE)
)

// Nouvelle recherche ou nouveau filtre (y compris Reset) → retour à la page 1
watch([searchQuery, selectedMode, selectedStatus, dateFrom, dateTo], () => {
  currentPage.value = 1
})

// La liste a rétréci (désactivation, archivage…) → dernière page qui existe encore
watch(() => filteredSessions.value.length, (length) => {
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
            All Sessions
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/60">
            Browse every scheduled training session (batch) across all trainings
          </p>
        </div>
      </div>

      <div class="flex items-center gap-3">
        <!-- Export Excel des sessions affichées (bouton secondaire) -->
        <button
          type="button"
          @click="exportToExcel"
          :disabled="exporting || filteredSessions.length === 0"
          :title="exportTitle"
          class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-all cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
        >
          <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-4l-4 4m0 0l-4-4m4 4V4"/></svg>
          <span class="hidden sm:inline">{{ exporting ? 'Exporting...' : 'Export to Excel' }}</span>
        </button>

        <RouterLink
          to="/sessions/new"
          class="bg-primary hover:bg-primary-dark text-white px-4 py-2.5 rounded-lg text-xs font-semibold shadow-xs flex items-center gap-2 transition-all cursor-pointer"
        >
          <svg class="w-4 h-4 stroke-[2]" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
          <span class="hidden sm:inline">Create Session</span>
        </RouterLink>
      </div>
      </div>
    </header>

    <!-- Main Body -->
    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-8">

      <!-- Message d'erreur -->
      <div v-if="errorMessage" class="bg-coral/10 border border-coral/30 text-coral text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>

      <!-- KPI Cards -->
      <div class="grid grid-cols-1 sm:grid-cols-3 gap-5">
        <div class="bg-white p-5 rounded-xl border border-mist shadow-xs flex items-center justify-between">
          <div>
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Total Sessions</p>
            <p class="text-2xl font-extrabold text-primary-dark mt-1">{{ activeSessions.length }}</p>
          </div>
          <div class="w-10 h-10 rounded-xl bg-primary-dark/10 text-primary-dark flex items-center justify-center font-bold text-xs"><svg class="w-5 h-5 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z"/></svg></div>
        </div>

        <div class="bg-white p-5 rounded-xl border border-mist shadow-xs flex items-center justify-between">
          <div>
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Trainings Covered</p>
            <p class="text-2xl font-extrabold text-primary mt-1">{{ formationsCovered }}</p>
          </div>
          <div class="w-10 h-10 rounded-xl bg-primary/10 text-primary flex items-center justify-center font-bold text-xs"><svg class="w-5 h-5 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253"/></svg></div>
        </div>

        <div class="bg-white p-5 rounded-xl border border-mist shadow-xs flex items-center justify-between">
          <div>
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Without Trainer</p>
            <p class="text-2xl font-extrabold text-gold mt-1">{{ sessionsWithoutTrainer }}</p>
          </div>
          <div class="w-10 h-10 rounded-xl bg-gold/15 text-gold flex items-center justify-center font-bold text-xs"><svg class="w-5 h-5 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z"/></svg></div>
        </div>
      </div>

      <!-- Filtres et recherche -->
      <div class="bg-white p-4 rounded-xl shadow-xs border border-mist flex flex-col md:flex-row gap-3 items-stretch md:items-center justify-between">
        <div class="flex flex-col sm:flex-row flex-wrap gap-3 items-stretch sm:items-center flex-1">
          <div class="relative flex-1 min-w-[220px]">
            <span class="absolute inset-y-0 left-0 flex items-center pl-3.5 pointer-events-none text-ink/40">
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"/></svg>
            </span>
            <input
              v-model="searchQuery"
              type="text"
              placeholder="Search by training title or batch label..."
              class="w-full pl-10 pr-4 py-2 border border-mist rounded-lg text-xs text-ink focus:outline-none focus:ring-2 focus:ring-primary"
            />
          </div>

          <select v-model="selectedMode" class="border border-mist rounded-lg px-3 py-2 text-xs text-ink bg-white focus:ring-2 focus:ring-primary cursor-pointer">
            <option value="ALL">All Modes</option>
            <option v-for="m in deliveryModes" :key="m.id" :value="m.id">{{ m.label }}</option>
          </select>

          <select v-model="selectedStatus" class="border border-mist rounded-lg px-3 py-2 text-xs text-ink bg-white focus:ring-2 focus:ring-primary cursor-pointer">
            <option value="ALL">All Statuses</option>
            <option v-for="s in sessionStatuses" :key="s.id" :value="s.code">{{ s.label }}</option>
          </select>

          <div class="flex items-center gap-1.5">
            <label class="text-[10px] font-bold text-ink/50 uppercase whitespace-nowrap">From</label>
            <input v-model="dateFrom" type="date" class="border border-mist rounded-lg px-2.5 py-2 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
          </div>
          <div class="flex items-center gap-1.5">
            <label class="text-[10px] font-bold text-ink/50 uppercase whitespace-nowrap">To</label>
            <input v-model="dateTo" type="date" class="border border-mist rounded-lg px-2.5 py-2 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
          </div>

          <button
            v-if="hasActiveFilters"
            @click="resetFilters"
            class="text-xs font-semibold text-coral hover:underline px-2 py-1 cursor-pointer"
          >
            Reset
          </button>
        </div>
      </div>

      <!-- Liste des sessions (accordéon) -->
      <div class="space-y-3">
        <div v-if="loading" class="p-12 text-center text-ink/40 text-sm bg-white rounded-xl border border-mist">
          Loading...
        </div>
        <div v-else-if="filteredSessions.length === 0" class="p-12 text-center text-ink/40 text-sm bg-white rounded-xl border border-mist">
          No sessions match your filtering criteria.
        </div>

        <div v-for="session in pagedSessions" :key="session.id" class="bg-white rounded-xl border border-mist shadow-xs overflow-hidden">
          <button
            type="button"
            @click="toggleSession(session.id)"
            class="w-full flex items-center justify-between gap-3 px-5 py-4 text-left cursor-pointer hover:bg-cream/50 transition-colors"
          >
            <div class="min-w-0">
              <div class="flex items-center gap-2 flex-wrap">
                <span :class="statusClass(session.statusCode)" class="px-2 py-0.5 rounded-full text-[9px] font-bold border uppercase tracking-wider">
                  {{ session.statusLabel }}
                </span>
                <p class="text-sm font-bold text-primary-dark">{{ batchLabel(session) }}</p>
                <RouterLink
                  :to="`/formations/${session.trainingId}`"
                  @click.stop
                  class="text-[10px] font-semibold text-primary hover:underline"
                >
                  {{ session.trainingTitle }}
                </RouterLink>
              </div>
              <p class="text-xs text-ink/50 mt-0.5">
                {{ session.startDate }} → {{ session.endDate }} · {{ session.deliveryModeLabel }}
                <span v-if="session.maxParticipants"> · Max {{ session.maxParticipants }}</span>
              </p>
            </div>
            <div class="flex items-center gap-3 flex-shrink-0">
              <span
                :class="session.trainerCount === 0 ? 'text-gold' : 'text-ink/50'"
                class="text-[10px] font-bold uppercase"
              >
                {{ session.trainerCount }} {{ session.trainerCount === 1 ? 'trainer' : 'trainers' }}
              </span>
              <svg :class="isSessionOpen(session.id) ? 'rotate-180' : ''" class="w-3.5 h-3.5 text-ink/40 transition-transform" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
              </svg>
            </div>
          </button>

          <!-- Contenu déplié -->
          <div v-if="isSessionOpen(session.id)" class="px-5 pb-4 border-t border-mist/60 pt-3 space-y-3">
            <div v-if="session.countryName || session.roomName" class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider">Country</p>
                <p class="text-xs font-semibold text-primary-dark">{{ session.countryName || '—' }}</p>
              </div>
              <div>
                <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider">Room</p>
                <p class="text-xs font-semibold text-primary-dark">{{ session.roomName || '—' }}</p>
              </div>
            </div>

            <div v-if="session.meetingLink">
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider">Meeting Link</p>
              <a :href="session.meetingLink" target="_blank" rel="noopener" class="text-xs font-medium text-primary hover:underline break-all">
                {{ session.meetingLink }}
              </a>
            </div>

            <div>
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider">Assigned Trainers</p>
              <div v-if="trainerNameList(session).length === 0" class="text-xs text-ink/40 italic">
                No trainer assigned to this session yet.
              </div>
              <div v-else class="flex flex-wrap gap-1.5 mt-1">
                <span v-for="name in trainerNameList(session)" :key="name" class="bg-cream text-primary-dark text-[10px] px-2 py-1 rounded border border-mist">
                  {{ name }}
                </span>
              </div>
            </div>
                        <!-- Motif d'annulation -->
            <div v-if="session.statusCode === 'CANCELLED' && session.statusComment" class="bg-coral/5 border border-coral/20 rounded-lg p-3">
              <p class="text-[10px] font-bold text-coral uppercase tracking-wider">Cancellation Reason</p>
              <p class="text-xs text-ink/80 mt-0.5">{{ session.statusComment }}</p>
            </div>

            <!-- Saisie du motif d'annulation -->
            <div v-if="cancellingId === session.id" class="border border-coral/30 rounded-lg p-3 space-y-2">
              <label class="block text-[10px] font-bold text-coral uppercase tracking-wider">Cancellation Reason *</label>
              <textarea
                v-model="cancelReason"
                rows="2"
                maxlength="255"
                placeholder="e.g. Trainer unavailable, not enough participants..."
                class="w-full border border-mist rounded-lg p-2.5 text-xs text-ink focus:ring-2 focus:ring-coral focus:outline-none resize-none"
              ></textarea>
              <div class="flex justify-end gap-2">
                <button @click="closeCancel" class="text-xs font-semibold text-ink/60 hover:bg-cream px-3 py-1.5 rounded-lg cursor-pointer">
                  Back
                </button>
                <button
                  @click="confirmCancel(session)"
                  :disabled="!cancelReason.trim()"
                  class="bg-coral text-white text-xs font-bold px-3 py-1.5 rounded-lg hover:opacity-90 cursor-pointer disabled:opacity-40 disabled:cursor-not-allowed"
                >
                  Confirm Cancellation
                </button>
              </div>
            </div>

            <!-- Actions (History : quel que soit le statut) -->
            <!-- Ordre : Cancel session ou Replan (selon le statut), puis History et Edit en icônes -->
            <div v-else class="pt-1 flex justify-end items-center gap-3">
              <button
                v-if="canCancel(session)"
                @click="openCancel(session)"
                class="text-xs font-semibold text-coral hover:underline cursor-pointer"
              >
                Cancel session
              </button>
              <button
                v-if="canReplan(session)"
                @click="replan(session)"
                class="bg-primary-dark text-white text-xs font-bold px-3 py-1.5 rounded-lg hover:bg-primary transition-colors cursor-pointer"
              >
                Replan
              </button>
              <!-- Historique (afficher / cacher) -->
              <button
                @click="toggleHistory(session)"
                :title="historySessionId === session.id ? 'Hide history' : 'History'"
                :aria-label="historySessionId === session.id ? 'Hide history' : 'History'"
                :class="historySessionId === session.id ? 'text-primary-dark' : 'text-ink/40'"
                class="p-1 hover:text-primary-dark transition-colors cursor-pointer"
              >
                <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
              </button>
              <RouterLink
                v-if="canEdit(session)"
                :to="`/sessions/${session.id}/edit`"
                title="Edit" aria-label="Edit"
                class="p-1 text-primary hover:text-primary-dark transition-colors cursor-pointer"
              >
                <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z"/></svg>
              </RouterLink>
            </div>

            <!-- Historique simple de la session, sous les actions -->
            <HistoryTimeline
              v-if="historySessionId === session.id"
              entity="TRAINING_SESSION"
              :entity-id="session.id"
              :labels="historyLabels"
            />
          </div>
        </div>
      </div>

      <!-- Pagination de la liste filtrée -->
      <Pagination v-model:page="currentPage" :page-size="PAGE_SIZE" :total="filteredSessions.length" />

    </main>
  </MainLayout>
</template>