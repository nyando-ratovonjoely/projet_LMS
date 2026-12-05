<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import MainLayout from '../../layouts/MainLayout.vue'
import { showToast } from '../../components/Toast.vue'
import HistoryTimeline from '../../components/history/HistoryTimeline.vue'
import { getErrorMessage } from '../../services/api'
import { getTraining, publishTraining, archiveTraining, assignTrainer, unassignTrainer, exportTrainingPdf } from '../../services/trainingService'
import { getTrainers } from '../../services/trainerService'
import { getReferences, getCompetencies } from '../../services/referenceService'
import { getHistory } from '../../services/historyService'
import { getQuiz, generateQuiz, createManualQuiz, importQuiz, downloadQuizTemplate } from '../../services/quizService'
import { fileLink } from '../../services/fileService'
import { getSessions } from '../../services/sessionService'

const route = useRoute()
const router = useRouter()

// ----- Données de la page -----
const formation = ref(null)    // formation complète venant de l'API
const refs = ref(null)         // listes de référence (libellés)
const competences = ref([])    // compétences (noms)
const trainers = ref([])       // tous les formateurs (onglet Trainers)
const loading = ref(true)
const errorMessage = ref('')

// Recharge la formation depuis l'API
const loadFormation = async () => {
  formation.value = await getTraining(route.params.id)
}

// Au chargement : listes de référence, compétences, formateurs, puis la formation et son quiz
onMounted(async () => {
  try {
    refs.value = await getReferences()
    competences.value = await getCompetencies()
    trainers.value = await getTrainers()
    await loadFormation()
    await loadQuiz()
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
})

// ----- Libellés (ids → textes lisibles) -----
const labelOf = (list, id) => list.find(item => item.id === id)?.label ?? '—'
const codeOf = (list, id) => list.find(item => item.id === id)?.code ?? ''

const statusCode = computed(() => codeOf(refs.value.trainingStatuses, formation.value.statusId))
const categoryLabel = computed(() => labelOf(refs.value.trainingCategories, formation.value.categoryId))
const modeLabel = computed(() => labelOf(refs.value.deliveryModes, formation.value.deliveryModeId))
const levelLabel = computed(() => labelOf(refs.value.trainingLevels, formation.value.levelId))
const providerLabel = computed(() => labelOf(refs.value.trainerTypes, formation.value.providerTypeId))

const targetRoleLabels = computed(() =>
  formation.value.targetRoleIds.map(id => labelOf(refs.value.targetRoles, id))
)

// Compétences : { nom, niveau } pour le tableau
const competencyRows = computed(() => {
  const rows = []
  for (const c of formation.value.competencies) {
    const competence = competences.value.find(x => x.id === c.competencyId)
    rows.push({
      name: competence ? competence.name : '—',
      level: labelOf(refs.value.competencyLevels, c.competencyLevelId)
    })
  }
  return rows
})

const lessonTypeLabel = (id) => labelOf(refs.value.lessonTypes, id)
const formatDate = (date) => new Date(date).toLocaleDateString()

// ----- Onglets -----
const tabs = computed(() => [
  { id: 'overview', label: 'Overview' },
  { id: 'modules', label: 'Modules', count: formation.value.modules.length },
  { id: 'sessions', label: 'Sessions', count: sessionsLoaded.value ? sessions.value.length : undefined },
  { id: 'trainers', label: 'Trainers', count: assignedTrainers.value.length },
  { id: 'quiz', label: 'Quiz' }
])

const activeTab = ref('overview')

// ----- Onglet Sessions (chargé à la première ouverture) -----
const sessions = ref([])          // sessions de cette formation
const sessionsLoaded = ref(false)
const loadingSessions = ref(false)

// Toutes les sessions (GET /api/sessions), puis seulement celles de cette formation,
// les plus récentes et à venir en premier
const loadSessions = async () => {
  loadingSessions.value = true
  try {
    const all = await getSessions()
    sessions.value = all
      .filter(s => s.trainingId === formation.value.id)
      .sort((a, b) => b.startDate.localeCompare(a.startDate))
    sessionsLoaded.value = true
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loadingSessions.value = false
  }
}

watch(activeTab, (tab) => {
  if (tab === 'sessions' && !sessionsLoaded.value && !loadingSessions.value) loadSessions()
})

// Résumé : à venir (PLANNED ou IN_PROGRESS), terminées, annulées
const upcomingSessionCount = computed(() =>
  sessions.value.filter(s => s.statusCode === 'PLANNED' || s.statusCode === 'IN_PROGRESS').length)
const completedSessionCount = computed(() => sessions.value.filter(s => s.statusCode === 'COMPLETED').length)
const cancelledSessionCount = computed(() => sessions.value.filter(s => s.statusCode === 'CANCELLED').length)

// Durée en jours, début et fin compris (dates "AAAA-MM-JJ")
const sessionDays = (session) =>
  Math.round((new Date(session.endDate) - new Date(session.startDate)) / 86400000) + 1

// Lieu : salle et pays, ou "Online"
const sessionPlace = (session) => {
  const parts = [session.roomName, session.countryName].filter(Boolean)
  return parts.length ? parts.join(', ') : 'Online'
}

// Formateurs : séparés par "|" dans l'API, affichés séparés par des virgules
const sessionTrainers = (session) =>
  session.trainerNames ? session.trainerNames.split('|').join(', ') : 'No trainer assigned'

// Couleur du badge (comme dans la liste des sessions)
const sessionStatusClass = (code) => ({
  'bg-gold/15 text-gold-dark border-gold/30': code === 'PLANNED',
  'bg-primary/10 text-primary border-primary/30': code === 'IN_PROGRESS',
  'bg-ink/10 text-ink/60 border-ink/20': code === 'COMPLETED',
  'bg-coral/10 text-coral border-coral/30': code === 'CANCELLED'
})

// ----- Publication -----
const publish = async () => {
  errorMessage.value = ''
  try {
    const message = statusCode.value === 'ARCHIVED' ? 'Training republished.' : 'Training published.'
    await publishTraining(formation.value.id)
    await loadFormation()
    showToast(message)
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

// Archiver la formation (après confirmation), puis la recharger
const archive = async () => {
  if (!confirm(`Archive "${formation.value.title}"? It will be hidden from the catalog and can be republished later.`)) {
    return
  }
  errorMessage.value = ''
  try {
    await archiveTraining(formation.value.id)
    await loadFormation()
    showToast('Training archived.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

// ----- Modules : leçons dépliables -----
const openLessonIds = ref([])
const isLessonOpen = (lessonId) => openLessonIds.value.includes(lessonId)
const toggleLesson = (lessonId) => {
  if (isLessonOpen(lessonId)) {
    openLessonIds.value = openLessonIds.value.filter(id => id !== lessonId)
  } else {
    openLessonIds.value.push(lessonId)
  }
}

// ----- Aperçu d'un PDF (fenêtre dans la page) -----
const previewFile = ref(null)   // { name, url } du PDF affiché, ou null si la fenêtre est fermée

const openPreview = (attachment) => {
  previewFile.value = { name: attachment.name, url: fileLink(attachment.fileUrl) }
}

const closePreview = () => {
  previewFile.value = null
}

// ----- Formateurs -----
const assignedTrainers = computed(() =>
  trainers.value.filter(t => formation.value.trainerIds.includes(t.id))
)

// Formateurs actifs pas encore affectés
const availableTrainers = computed(() =>
  trainers.value.filter(t => t.active && !formation.value.trainerIds.includes(t.id))
)

const suggestedTrainers = computed(() => availableTrainers.value.slice(0, 3))
const hasOtherTrainers = computed(() => availableTrainers.value.length > 3)

const isOthersSearchOpen = ref(false)
const othersSearchQuery = ref('')

const filteredOtherTrainers = computed(() => {
  const query = othersSearchQuery.value.toLowerCase().trim()
  const rest = availableTrainers.value.slice(3)
  if (!query) return rest
  return rest.filter(t =>
    `${t.firstName} ${t.lastName}`.toLowerCase().includes(query) ||
    (t.specialty && t.specialty.toLowerCase().includes(query))
  )
})

// Affecter un formateur, puis recharger la formation
const addTrainer = async (trainerId) => {
  errorMessage.value = ''
  try {
    await assignTrainer(formation.value.id, trainerId)
    await loadFormation()
    showToast('Trainer assigned.')
    if (showTrainerHistory.value) await loadTrainerHistory()
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

// Retirer un formateur, puis recharger la formation
const removeTrainer = async (trainerId) => {
  errorMessage.value = ''
  try {
    await unassignTrainer(formation.value.id, trainerId)
    await loadFormation()
    showToast('Trainer removed.')
    if (showTrainerHistory.value) await loadTrainerHistory()
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

// ----- Historique des affectations de formateurs -----
const trainerHistory = ref([])   // { date, action, trainerId, adminName }

// Transforme "3,5" en liste d'ids [3, 5] (texte vide → liste vide)
const toIdList = (text) => (text ? text.split(',').map(Number) : [])

// Lit l'historique de la formation et garde seulement les changements de formateurs
const loadTrainerHistory = async () => {
  const rows = await getHistory('TRAINING', formation.value.id)
  const events = []
  for (const row of rows) {
    if (row.fieldName !== 'trainerIds') continue

    const oldIds = toIdList(row.oldValue)
    const newIds = toIdList(row.newValue)

    // Dans la nouvelle valeur mais pas dans l'ancienne → affecté
    for (const id of newIds) {
      if (!oldIds.includes(id)) {
        events.push({ date: row.actionDate, action: 'ASSIGNED', trainerId: id, adminName: row.adminName })
      }
    }
    // Dans l'ancienne valeur mais pas dans la nouvelle → retiré
    for (const id of oldIds) {
      if (!newIds.includes(id)) {
        events.push({ date: row.actionDate, action: 'REMOVED', trainerId: id, adminName: row.adminName })
      }
    }
  }
  trainerHistory.value = events
}

// Historique affiché ou caché (caché par défaut)
const showTrainerHistory = ref(false)

// Bouton : affiche (et charge) ou cache l'historique
const toggleTrainerHistory = async () => {
  showTrainerHistory.value = !showTrainerHistory.value
  if (showTrainerHistory.value) {
    try {
      await loadTrainerHistory()
    } catch (error) {
      errorMessage.value = getErrorMessage(error)
    }
  }
}

// Nom d'un formateur à partir de son id
const trainerName = (id) => {
  const trainer = trainers.value.find(t => t.id === id)
  return trainer ? `${trainer.firstName} ${trainer.lastName}` : `Trainer #${id}`
}

const formatDateTime = (date) => new Date(date).toLocaleString()

// ----- Quiz -----
const quiz = ref(null)              // quiz de la formation (ou NOT_GENERATED)
const generatingQuiz = ref(false)

const loadQuiz = async () => {
  quiz.value = await getQuiz(route.params.id)
  chosenCount.value = quiz.value.numberOfQuestions   // pré-rempli avec le nombre calculé
}

// Nombre de questions choisi avant la création (IA ou à la main) ; l'import Excel prend celui du fichier
const chosenCount = ref(null)
// Durée affichée pendant le changement (minutes par question : lues dans la configuration, via l'API)
const chosenDuration = computed(() => {
  if (!quiz.value?.minutesPerQuestion || !chosenCount.value) return quiz.value?.durationMinutes
  return Math.ceil(chosenCount.value * quiz.value.minutesPerQuestion)
})

// Générer le quiz (une seule fois), puis ouvrir la page de relecture
const generate = async () => {
  if (!confirm('Generate the quiz with AI? This can only be done once for this training.')) return
  errorMessage.value = ''
  generatingQuiz.value = true
  try {
    await generateQuiz(formation.value.id, chosenCount.value)
    router.push(`/formations/${formation.value.id}/quiz-validation`)
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    generatingQuiz.value = false
  }
}

// Créer le quiz à la main (sans l'IA) : questions vides, à remplir dans la page de relecture
const createManually = async () => {
  if (!confirm('Create the quiz manually? Empty questions will be created; this can only be done once for this training.')) return
  errorMessage.value = ''
  generatingQuiz.value = true
  try {
    await createManualQuiz(formation.value.id, chosenCount.value)
    router.push(`/formations/${formation.value.id}/quiz-validation`)
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    generatingQuiz.value = false
  }
}

// Importer un quiz existant depuis un fichier Excel : le bouton ouvre le choix du fichier (champ caché)
const importInput = ref(null)       // le champ <input type="file"> caché
const importingQuiz = ref(false)
const importError = ref('')         // message général de l'import
const importDetails = ref([])       // une erreur par ligne du fichier ("Line 7: Answer C is empty")

const chooseImportFile = () => {
  importInput.value.click()
}

const importFromExcel = async (event) => {
  const file = event.target.files[0]
  event.target.value = ''           // permet de rechoisir le même fichier après une correction
  if (!file) return
  errorMessage.value = ''
  importError.value = ''
  importDetails.value = []
  importingQuiz.value = true
  try {
    await importQuiz(formation.value.id, file)
    router.push(`/formations/${formation.value.id}/quiz-validation`)
  } catch (error) {
    importError.value = getErrorMessage(error)
    importDetails.value = error.response?.data?.details || []
  } finally {
    importingQuiz.value = false
  }
}

const downloadTemplate = async () => {
  try {
    await downloadQuizTemplate()
  } catch {
    importError.value = 'The template could not be downloaded. Please try again.'
  }
}

// ----- Historique simple -----
const showHistory = ref(false)

// Libellés des champs enregistrés dans l'historique (méthode snapshot de TrainingService)
const historyLabels = {
  title: 'Title',
  description: 'Description',
  categoryId: 'Category',
  numberOfDays: 'Days',
  deliveryModeId: 'Delivery mode',
  levelId: 'Level',
  providerTypeId: 'Provider',
  maxParticipants: 'Max participants',
  outline: 'Outline',
  outcomes: 'Outcomes',
  targetRoleIds: 'Target population',
  competencies: 'Competencies',
  trainerIds: 'Trainers',
  structure: 'Structure'
}

// ----- Export de la fiche PDF de la formation -----
const exportingPdf = ref(false)

// Télécharge le fichier : lien <a> temporaire vers le Blob reçu du backend
const exportPdf = async () => {
  errorMessage.value = ''
  exportingPdf.value = true
  try {
    const blob = await exportTrainingPdf(formation.value.id)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `training-${formation.value.id}.pdf`
    link.click()
    URL.revokeObjectURL(url)
  } catch {
    // Avec responseType 'blob', le corps d'erreur n'est pas du JSON lisible : message générique
    errorMessage.value = 'Export failed. Please try again.'
  } finally {
    exportingPdf.value = false
  }
}
</script>

<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <div v-if="loading" class="flex-1 flex items-center justify-center text-sm text-ink/50">
      Loading...
    </div>

    <div v-else-if="!formation" class="flex-1 flex items-center justify-center text-sm text-ink/50">
      {{ errorMessage || 'Training not found.' }}
    </div>

    <template v-else>
      <!-- Top Bar -->
      <header class="bg-white border-b border-mist sticky top-0 z-10 shadow-xs">
        <div class="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-6">
        <div class="flex items-center gap-4 mb-4">
          <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink hover:bg-cream">
            <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
          </button>
          <RouterLink to="/formations" class="text-ink/70 hover:text-primary-dark text-xs font-semibold flex items-center gap-2 cursor-pointer">
            <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
            Back to Catalog
          </RouterLink>
        </div>

        <div class="flex flex-col sm:flex-row sm:items-start sm:justify-between gap-4">
          <div class="min-w-0">
            <div class="flex items-center gap-2 flex-wrap">
              <span
                :class="{
                  'bg-primary/10 text-primary border-primary/30': statusCode === 'PUBLISHED',
                  'bg-gold/15 text-gold-dark border-gold/30': statusCode === 'DRAFT',
                  'bg-coral/10 text-coral border-coral/30': statusCode === 'ARCHIVED'
                }"
                class="px-2.5 py-1 rounded-full text-[10px] font-bold border uppercase tracking-wider"
              >
                {{ statusCode }}
              </span>
              <span class="text-[11px] font-semibold text-ink/50">{{ categoryLabel }}</span>
              <span class="text-[11px] font-semibold text-ink/40">· Created {{ formatDate(formation.createdAt) }}</span>
            </div>
            <h1 class="text-lg font-bold text-primary-dark leading-snug mt-1">{{ formation.title }}</h1>
            <p class="text-xs text-ink/60 mt-1 max-w-2xl">{{ formation.description || 'No description provided for this course.' }}</p>
          </div>

          <!-- Actions : en haut Export PDF et Publish / Republish (en texte), en bas les 3 icônes -->
          <div class="flex flex-col items-start sm:items-end gap-2 flex-shrink-0">
            <div class="flex items-center gap-2">
            <!-- Exporter la fiche PDF (même bouton que les exports Excel des listes) -->
            <button
              type="button"
              @click="exportPdf"
              :disabled="exportingPdf"
              class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-all cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
            >
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-4l-4 4m0 0l-4-4m4 4V4"/></svg>
              <span>{{ exportingPdf ? 'Exporting...' : 'Export PDF' }}</span>
            </button>
            <!-- Publier (brouillon) -->
            <button
              v-if="statusCode === 'DRAFT'"
              type="button"
              @click="publish"
              class="bg-primary-dark hover:bg-primary text-white px-4 py-2.5 rounded-lg text-xs font-bold shadow-xs flex items-center gap-2 transition-all cursor-pointer"
            >
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-8l-4-4m0 0L8 8m4-4v12"/></svg>
              <span>Publish</span>
            </button>
            <!-- Republier (archivée) -->
            <button
              v-if="statusCode === 'ARCHIVED'"
              type="button"
              @click="publish"
              class="bg-primary-dark hover:bg-primary text-white px-4 py-2.5 rounded-lg text-xs font-bold shadow-xs flex items-center gap-2 transition-all cursor-pointer"
            >
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15"/></svg>
              <span>Republish</span>
            </button>
            </div>

            <!-- En bas : les 3 icônes (info-bulle + aria-label) -->
            <div class="flex items-center gap-2">
            <!-- Modifier -->
            <RouterLink
              :to="`/formations/${formation.id}/edit`"
              title="Edit" aria-label="Edit"
              class="p-1 text-primary hover:text-primary-dark transition-colors cursor-pointer"
            >
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z"/></svg>
            </RouterLink>
            <!-- Archiver (réversible : une boîte d'archive, pas une poubelle) -->
            <button
              v-if="statusCode !== 'ARCHIVED'"
              type="button"
              @click="archive"
              title="Archive" aria-label="Archive"
              class="p-1 text-coral/80 hover:text-coral transition-colors cursor-pointer"
            >
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M5 8h14M5 8a2 2 0 110-4h14a2 2 0 110 4M5 8v10a2 2 0 002 2h10a2 2 0 002-2V8m-9 4h4"/></svg>
            </button>
            <!-- Historique (afficher / cacher) -->
            <button
              type="button"
              @click="showHistory = !showHistory"
              :title="showHistory ? 'Hide history' : 'History'" :aria-label="showHistory ? 'Hide history' : 'History'"
              :class="showHistory ? 'text-primary-dark' : 'text-ink/40'"
              class="p-1 hover:text-primary-dark transition-colors cursor-pointer"
            >
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
            </button>
            </div>
          </div>
        </div>

        <!-- Tabs -->
        <nav class="flex items-center gap-1 mt-6 -mb-6 overflow-x-auto">
          <button
            v-for="tab in tabs"
            :key="tab.id"
            @click="activeTab = tab.id"
            :class="activeTab === tab.id ? 'border-primary text-primary' : 'border-transparent text-ink/50 hover:text-primary-dark'"
            class="px-4 py-3 text-xs font-bold uppercase tracking-wider border-b-2 whitespace-nowrap transition-colors cursor-pointer"
          >
            {{ tab.label }}
            <span v-if="tab.count !== undefined" class="ml-1 text-[10px] font-semibold text-ink/40">({{ tab.count }})</span>
          </button>
        </nav>
        </div>
      </header>

      <!-- Tab Content -->
      <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-6">

        <!-- Message d'erreur -->
        <div v-if="errorMessage" class="bg-coral/10 border border-coral/30 text-coral text-xs font-semibold rounded-lg p-4">
          {{ errorMessage }}
        </div>

        <!-- Historique simple (rechargé à chaque ouverture : v-if recrée le composant) -->
        <HistoryTimeline v-if="showHistory" entity="TRAINING" :entity-id="formation.id" :labels="historyLabels" />

        <!-- ===================== OVERVIEW ===================== -->
        <div v-if="activeTab === 'overview'" class="space-y-4">

          <div class="bg-white rounded-xl border border-mist shadow-xs p-6 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            <div>
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Mode</p>
              <p class="text-xs font-semibold text-primary-dark">{{ modeLabel }}</p>
            </div>
            <div>
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Level</p>
              <p class="text-xs font-semibold text-primary-dark">{{ levelLabel }}</p>
            </div>
            <div>
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Provider</p>
              <p class="text-xs font-semibold text-primary-dark">{{ providerLabel }}</p>
            </div>
            <div>
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Max Participants</p>
              <p class="text-xs font-semibold text-primary-dark">{{ formation.maxParticipants || '—' }}</p>
            </div>
          </div>

          <div class="bg-white rounded-xl border border-mist shadow-xs p-6">
            <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-2">Target Population</p>
            <div v-if="targetRoleLabels.length" class="flex flex-wrap gap-1.5">
              <span v-for="role in targetRoleLabels" :key="role" class="bg-cream text-primary-dark text-[10px] px-2 py-1 rounded border border-mist">
                {{ role }}
              </span>
            </div>
            <p v-else class="text-xs text-ink/40 italic">No target population defined.</p>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div class="bg-white rounded-xl border border-mist shadow-xs p-6">
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-2">Training Outline</p>
              <p v-if="formation.outline" class="text-xs text-ink/80 whitespace-pre-line leading-relaxed">{{ formation.outline }}</p>
              <p v-else class="text-xs text-ink/40 italic">No outline provided.</p>
            </div>
            <div class="bg-white rounded-xl border border-mist shadow-xs p-6">
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-2">Training Outcomes</p>
              <p v-if="formation.outcomes" class="text-xs text-ink/80 whitespace-pre-line leading-relaxed">{{ formation.outcomes }}</p>
              <p v-else class="text-xs text-ink/40 italic">No outcomes provided.</p>
            </div>
          </div>

          <div class="bg-white rounded-xl border border-mist shadow-xs p-6">
            <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-2">Linked Competencies</p>
            <table v-if="competencyRows.length" class="w-full text-left border-collapse">
              <thead>
                <tr class="border-b border-mist text-[10px] font-bold text-ink/50 uppercase tracking-wider">
                  <th class="py-2 pr-4">Competency</th>
                  <th class="py-2">Level</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-mist/60">
                <tr v-for="(comp, ci) in competencyRows" :key="ci">
                  <td class="py-2 pr-4 text-xs font-semibold text-primary-dark">{{ comp.name }}</td>
                  <td class="py-2 text-xs text-ink/70">{{ comp.level }}</td>
                </tr>
              </tbody>
            </table>
            <p v-else class="text-xs text-ink/40 italic">No competencies linked.</p>
          </div>
        </div>

        <!-- ===================== MODULES ===================== -->
        <div v-else-if="activeTab === 'modules'" class="space-y-4">
          <div v-if="formation.modules.length === 0" class="bg-white p-10 rounded-xl border border-mist text-center">
            <p class="text-sm text-ink/50">No modules have been added to this training yet.</p>
            <RouterLink :to="`/formations/${formation.id}/edit`" class="mt-3 inline-block text-xs font-bold text-primary hover:underline cursor-pointer">
              Add modules in the edit form →
            </RouterLink>
          </div>

          <div v-for="(mod, mi) in formation.modules" :key="mod.id" class="bg-white rounded-xl border border-mist shadow-xs overflow-hidden">
            <div class="flex items-center gap-3 px-6 py-4 bg-cream border-b border-mist">
              <span class="w-6 h-6 rounded-md bg-primary-dark text-white text-[10px] font-bold flex items-center justify-center flex-shrink-0">{{ mi + 1 }}</span>
              <p class="text-sm font-bold text-primary-dark">{{ mod.title }}</p>
            </div>
            <div v-for="(lesson, li) in mod.lessons" :key="lesson.id" class="border-t border-mist/60">
              <button
                type="button"
                @click="toggleLesson(lesson.id)"
                class="w-full flex items-center gap-3 px-6 py-3 text-left cursor-pointer hover:bg-cream/50 transition-colors"
              >
                <span class="text-[10px] font-bold text-ink/40 w-10 flex-shrink-0">{{ mi + 1 }}.{{ li + 1 }}</span>
                <div class="flex-1 min-w-0">
                  <p class="text-xs font-semibold text-ink truncate" :title="lesson.title">{{ lesson.title }}</p>
                  <p class="text-[10px] text-ink/50">
                    {{ lessonTypeLabel(lesson.lessonTypeId) }} · {{ lesson.durationMinutes }} min · {{ lesson.attachments.length }} {{ lesson.attachments.length === 1 ? 'attachment' : 'attachments' }}
                  </p>
                </div>
                <svg :class="isLessonOpen(lesson.id) ? 'rotate-180' : ''" class="w-3.5 h-3.5 text-ink/40 transition-transform flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
                </svg>
              </button>

              <div v-if="isLessonOpen(lesson.id)" class="px-6 pb-4 pl-16 space-y-2 bg-cream/30">
                <div v-if="lesson.attachments.length === 0" class="text-xs text-ink/40 italic">
                  No document or external link attached to this lesson.
                </div>
                <div v-for="att in lesson.attachments" :key="att.id" class="flex items-center gap-2 bg-white border border-mist rounded-lg px-3 py-2">
                  <svg v-if="att.externalLink" class="w-4 h-4 flex-shrink-0 text-primary" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M13.828 10.172a4 4 0 00-5.656 0l-4 4a4 4 0 105.656 5.656l1.102-1.101m-.758-4.899a4 4 0 005.656 0l4-4a4 4 0 00-5.656-5.656l-1.1 1.1"/></svg>
                  <svg v-else class="w-4 h-4 flex-shrink-0 text-primary" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z"/></svg>

                  <!-- Lien externe : s'ouvre dans un nouvel onglet -->
                  <a
                    v-if="att.externalLink"
                    :href="att.externalLink"
                    target="_blank"
                    rel="noopener"
                    class="text-xs font-medium text-primary hover:underline break-all"
                  >
                    {{ att.name }}
                  </a>

                  <!-- PDF importé : s'affiche dans la page -->
                  <button
                    v-else-if="att.fileUrl"
                    type="button"
                    @click="openPreview(att)"
                    class="text-xs font-medium text-primary hover:underline break-all text-left cursor-pointer"
                  >
                    {{ att.name }} <span class="text-[9px] uppercase text-ink/40">(PDF)</span>
                  </button>

                  <!-- Ancien fichier (avant l'import) : seulement le nom -->
                  <span v-else class="text-xs font-medium text-ink/60 break-all" title="File not uploaded">
                    {{ att.name }} <span class="text-[9px] uppercase text-ink/40">({{ att.fileExtension }})</span>
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- ===================== SESSIONS ===================== -->
        <div v-else-if="activeTab === 'sessions'" class="space-y-4">

          <!-- Résumé + bouton de création (formation publiée seulement) -->
          <div class="bg-white rounded-xl border border-mist shadow-xs p-6 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
            <div class="flex items-center gap-6">
              <div>
                <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Upcoming</p>
                <p class="text-lg font-extrabold text-primary">{{ upcomingSessionCount }}</p>
              </div>
              <div>
                <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Completed</p>
                <p class="text-lg font-extrabold text-primary-dark">{{ completedSessionCount }}</p>
              </div>
              <div>
                <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Cancelled</p>
                <p class="text-lg font-extrabold text-coral">{{ cancelledSessionCount }}</p>
              </div>
            </div>
            <RouterLink
              v-if="statusCode === 'PUBLISHED'"
              :to="`/sessions/new?trainingId=${formation.id}`"
              class="bg-primary hover:bg-primary-dark text-white px-4 py-2.5 rounded-lg text-xs font-semibold shadow-xs flex items-center gap-2 transition-all cursor-pointer self-start sm:self-auto"
            >
              <svg class="w-4 h-4 stroke-[2]" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
              Plan a Session
            </RouterLink>
            <p v-else class="text-xs text-gold-dark font-semibold">Sessions can only be planned for a published training.</p>
          </div>

          <p v-if="loadingSessions" class="text-xs text-ink/40">Loading sessions...</p>
          <div v-else-if="sessionsLoaded && sessions.length === 0" class="bg-white p-10 rounded-xl border border-mist text-center">
            <p class="text-sm text-ink/50">No session planned for this training yet.</p>
          </div>

          <!-- Une carte par session -->
          <div v-else-if="sessionsLoaded" class="bg-white rounded-xl border border-mist shadow-xs divide-y divide-mist">
            <div v-for="session in sessions" :key="session.id" class="p-5 space-y-2">
              <div class="flex items-start justify-between gap-3">
                <div class="min-w-0">
                  <p class="text-xs font-semibold text-primary-dark">
                    {{ formatDate(session.startDate) }} → {{ formatDate(session.endDate) }}
                    <span class="text-ink/50 font-medium">· {{ sessionDays(session) }} {{ sessionDays(session) === 1 ? 'day' : 'days' }}</span>
                  </p>
                  <p class="text-[11px] text-ink/50">
                    {{ session.deliveryModeLabel }} · {{ sessionPlace(session) }}
                    <span v-if="session.maxParticipants"> · {{ session.maxParticipants }} {{ session.maxParticipants === 1 ? 'seat' : 'seats' }}</span>
                  </p>
                </div>
                <div class="flex items-center gap-3 flex-shrink-0">
                  <span :class="sessionStatusClass(session.statusCode)" class="px-2.5 py-1 rounded-full text-[10px] font-bold border">
                    {{ session.statusLabel }}
                  </span>
                  <RouterLink
                    v-if="session.statusCode === 'PLANNED'"
                    :to="`/sessions/${session.id}/edit`"
                    title="Edit" aria-label="Edit"
                    class="text-primary hover:text-primary-dark p-1 transition-colors cursor-pointer"
                  >
                    <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z"/></svg>
                  </RouterLink>
                </div>
              </div>

              <p class="text-[11px] text-ink/70">
                <span class="font-bold text-ink/50 uppercase tracking-wider text-[10px]">Trainers:</span>
                {{ sessionTrainers(session) }}
              </p>

              <a v-if="session.meetingLink" :href="session.meetingLink" target="_blank" rel="noopener" class="text-xs font-medium text-primary hover:underline break-all inline-block">
                {{ session.meetingLink }}
              </a>

              <div v-if="session.statusCode === 'CANCELLED' && session.statusComment" class="bg-coral/5 border border-coral/20 rounded-lg p-3">
                <p class="text-[10px] font-bold text-coral uppercase tracking-wider">Cancellation Reason</p>
                <p class="text-xs text-ink/80 mt-0.5">{{ session.statusComment }}</p>
              </div>
            </div>
          </div>
        </div>

        <!-- ===================== TRAINERS (AFFECTATION) ===================== -->
        <div v-else-if="activeTab === 'trainers'" class="space-y-4">

          <div v-if="statusCode !== 'PUBLISHED'" class="bg-gold/10 border border-gold/30 text-gold-dark text-xs font-semibold p-4 rounded-xl">
            Trainer assignment is only available while this training is published.
          </div>

          <template v-else>
            <div class="bg-white rounded-xl border border-mist shadow-xs p-5 space-y-3">
              <p class="text-xs font-bold text-primary-dark uppercase tracking-wider">Assigned Trainers ({{ assignedTrainers.length }})</p>

              <div v-if="assignedTrainers.length === 0" class="text-xs text-ink/40 italic">
                No trainer assigned to this training yet.
              </div>

              <div v-for="trainer in assignedTrainers" :key="trainer.id" class="flex items-center justify-between border border-mist rounded-lg px-4 py-2.5">
                <div class="flex items-center gap-3">
                  <div class="w-8 h-8 rounded-full bg-primary-dark/10 text-primary-dark font-bold flex items-center justify-center text-xs flex-shrink-0">
                    {{ trainer.firstName.charAt(0) }}{{ trainer.lastName.charAt(0) }}
                  </div>
                  <div>
                    <p class="text-xs font-semibold text-primary-dark">{{ trainer.firstName }} {{ trainer.lastName }}</p>
                    <p class="text-[10px] text-ink/50">{{ trainer.specialty }} · {{ trainer.trainerTypeLabel }}</p>
                  </div>
                </div>
                <button @click="removeTrainer(trainer.id)" class="text-coral text-xs font-semibold hover:underline cursor-pointer">
                  Remove
                </button>
              </div>
            </div>

            <div class="bg-white rounded-xl border border-mist shadow-xs p-5 space-y-3">
              <p class="text-xs font-bold text-primary-dark uppercase tracking-wider">Assign a Trainer</p>

              <div v-if="availableTrainers.length === 0" class="text-xs text-ink/40 italic">
                All active trainers are already assigned to this training.
              </div>

              <div v-else class="flex flex-wrap gap-2 items-center">
                <button
                  v-for="trainer in suggestedTrainers"
                  :key="trainer.id"
                  @click="addTrainer(trainer.id)"
                  class="bg-cream hover:bg-mist text-primary-dark border border-mist text-xs font-medium px-2.5 py-1.5 rounded-lg transition-all cursor-pointer flex items-center gap-1.5"
                >
                  <span>+</span> {{ trainer.firstName }} {{ trainer.lastName }}
                  <span class="text-[10px] text-ink/40">({{ trainer.trainerTypeLabel }})</span>
                </button>

                <button
                  v-if="hasOtherTrainers"
                  @click="isOthersSearchOpen = !isOthersSearchOpen"
                  :class="isOthersSearchOpen ? 'bg-primary-dark text-white' : 'bg-white text-primary-dark border border-mist hover:bg-cream'"
                  class="text-xs font-bold px-2.5 py-1.5 rounded-lg transition-all cursor-pointer"
                >
                  {{ isOthersSearchOpen ? '← Close' : 'Others' }}
                </button>
              </div>

              <div v-if="isOthersSearchOpen" class="pt-2 border-t border-mist space-y-2">
                <input
                  v-model="othersSearchQuery"
                  type="text"
                  placeholder="Search a trainer by name or specialty..."
                  class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"
                />
                <div v-if="filteredOtherTrainers.length === 0" class="text-xs text-ink/40 italic">
                  No trainer matches your search.
                </div>
                <div v-else class="flex flex-wrap gap-2">
                  <button
                    v-for="trainer in filteredOtherTrainers"
                    :key="trainer.id"
                    @click="addTrainer(trainer.id)"
                    class="bg-cream hover:bg-mist text-primary-dark border border-mist text-xs font-medium px-2.5 py-1.5 rounded-lg transition-all cursor-pointer flex items-center gap-1.5"
                  >
                    <span>+</span> {{ trainer.firstName }} {{ trainer.lastName }}
                    <span class="text-[10px] text-ink/40">({{ trainer.trainerTypeLabel }})</span>
                  </button>
                </div>
              </div>
            </div>
          </template>

          <!-- Historique des affectations : affiché avec un bouton -->
          <div class="text-right">
            <button @click="toggleTrainerHistory" class="text-xs font-bold text-primary hover:underline cursor-pointer">
              {{ showTrainerHistory ? 'Hide assignment history' : 'Show assignment history' }}
            </button>
          </div>

          <div v-if="showTrainerHistory" class="bg-white rounded-xl border border-mist shadow-xs p-5 space-y-3">
            <p class="text-xs font-bold text-primary-dark uppercase tracking-wider">Assignment History</p>

            <div v-if="trainerHistory.length === 0" class="text-xs text-ink/40 italic">
              No trainer has been assigned or removed yet.
            </div>

            <div v-for="(event, index) in trainerHistory" :key="index"
                 class="flex items-center gap-3 text-xs border-b border-mist/60 last:border-b-0 py-2">
              <span class="text-ink/50 whitespace-nowrap">{{ formatDateTime(event.date) }}</span>
              <span
                :class="event.action === 'ASSIGNED' ? 'bg-primary/10 text-primary' : 'bg-coral/10 text-coral'"
                class="px-2 py-0.5 rounded-md font-semibold"
              >
                {{ event.action === 'ASSIGNED' ? 'Assigned' : 'Removed' }}
              </span>
              <span class="font-semibold text-primary-dark">{{ trainerName(event.trainerId) }}</span>
              <span v-if="event.adminName" class="text-ink/40">by {{ event.adminName }}</span>
            </div>
          </div>
        </div>

        <!-- ===================== QUIZ ===================== -->
        <div v-else-if="activeTab === 'quiz'" class="space-y-4">
          <div v-if="!quiz" class="text-xs text-ink/40 italic">Loading...</div>

          <!-- Pas encore de quiz -->
          <div v-else-if="quiz.statusCode === 'NOT_GENERATED'" class="bg-white rounded-xl border border-mist shadow-xs p-8 text-center space-y-3">
            <p class="text-sm font-bold text-primary-dark">One quiz per training</p>
            <p class="text-xs text-ink/60 max-w-md mx-auto">
              Based on {{ quiz.totalLessonMinutes }} minutes of lessons, the suggested number is
              {{ quiz.numberOfQuestions }} questions. You can change it for the AI ({{ quiz.aiMaxQuestions }} maximum)
              or a manual quiz ({{ quiz.maxQuestions }} maximum); an imported Excel file sets its own number of questions.
              It can be created only once; you will then review it (questions can be added or removed) and validate it.
            </p>
            <p v-if="quiz.totalLessonMinutes === 0" class="text-xs text-coral font-semibold">
              Add at least one lesson to this training before generating its quiz.
            </p>
            <p v-else-if="statusCode === 'ARCHIVED'" class="text-xs text-coral font-semibold">
              An archived training cannot get a quiz.
            </p>
            <!-- Trois façons de créer le quiz (mêmes conditions) : par l'IA, à la main, ou import Excel -->
            <div v-else class="flex flex-wrap items-center justify-center gap-2">
              <!-- Nombre de questions (IA et création manuelle) ; la durée suit -->
              <div class="w-full flex items-center justify-center gap-2 pb-1">
                <label for="quiz-count" class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Number of questions</label>
                <input id="quiz-count" v-model.number="chosenCount" type="number" min="1" :max="quiz.maxQuestions"
                  class="w-20 border border-mist rounded-lg px-2 py-1.5 text-xs text-ink text-center focus:ring-2 focus:ring-primary focus:outline-none"/>
                <span class="text-[11px] text-ink/60">→ {{ chosenDuration }}-minute quiz</span>
              </div>
              <button
                @click="generate"
                :disabled="generatingQuiz || importingQuiz"
                class="bg-primary hover:bg-primary-dark text-white px-5 py-2.5 rounded-lg text-xs font-bold cursor-pointer transition-colors disabled:opacity-50 disabled:cursor-wait"
              >
                {{ generatingQuiz ? 'Generating...' : 'Generate Quiz with AI' }}
              </button>
              <button
                @click="createManually"
                :disabled="generatingQuiz || importingQuiz"
                class="border border-mist text-primary-dark hover:bg-cream px-5 py-2.5 rounded-lg text-xs font-bold cursor-pointer transition-colors disabled:opacity-50 disabled:cursor-wait"
              >
                Create manually
              </button>
              <button
                @click="chooseImportFile"
                :disabled="generatingQuiz || importingQuiz"
                class="border border-mist text-primary-dark hover:bg-cream px-5 py-2.5 rounded-lg text-xs font-bold cursor-pointer transition-colors disabled:opacity-50 disabled:cursor-wait"
              >
                {{ importingQuiz ? 'Importing…' : 'Import from Excel' }}
              </button>
              <input ref="importInput" type="file" accept=".xlsx" class="hidden" @change="importFromExcel" />
              <button @click="downloadTemplate" class="w-full text-[11px] font-semibold text-primary hover:underline cursor-pointer">
                Download template
              </button>
            </div>

            <!-- Erreurs de l'import : le message, puis une erreur par ligne du fichier -->
            <div v-if="importError" class="bg-coral/10 border border-coral/30 rounded-lg p-4 text-left max-w-md mx-auto">
              <p class="text-xs text-coral font-semibold">{{ importError }}</p>
              <ul v-if="importDetails.length" class="mt-2 space-y-0.5 list-disc list-inside text-[11px] text-coral max-h-48 overflow-y-auto">
                <li v-for="(detail, index) in importDetails" :key="index">{{ detail }}</li>
              </ul>
            </div>
          </div>

          <!-- Quiz généré, à relire -->
          <div v-else-if="quiz.statusCode === 'GENERATED'" class="bg-white rounded-xl border border-mist shadow-xs p-8 text-center space-y-3">
            <p class="text-sm font-bold text-gold-dark">Quiz generated — waiting for review</p>
            <p class="text-xs text-ink/60">{{ quiz.numberOfQuestions }} questions · {{ quiz.durationMinutes }} min</p>
            <RouterLink :to="`/formations/${formation.id}/quiz-validation`" class="inline-block bg-primary hover:bg-primary-dark text-white px-5 py-2.5 rounded-lg text-xs font-bold cursor-pointer transition-colors">
              Review &amp; Validate Quiz
            </RouterLink>
          </div>

          <!-- Quiz validé -->
          <div v-else class="bg-white rounded-xl border border-mist shadow-xs p-8 text-center space-y-3">
            <p class="text-sm font-bold text-primary flex items-center justify-center gap-1.5"><svg class="w-5 h-5 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/></svg> Quiz validated</p>
            <p class="text-xs text-ink/60">{{ quiz.numberOfQuestions }} questions · {{ quiz.durationMinutes }} min</p>
            <RouterLink :to="`/formations/${formation.id}/quiz-validation`" class="inline-block border border-mist text-primary-dark hover:bg-cream px-5 py-2.5 rounded-lg text-xs font-bold cursor-pointer transition-colors">
              View Quiz
            </RouterLink>
          </div>
        </div>

        <!-- Fenêtre d'aperçu d'un PDF -->
        <div v-if="previewFile"
             class="fixed inset-0 z-50 bg-ink/50 flex items-center justify-center p-4"
             @click.self="closePreview">
          <div class="bg-white rounded-xl w-full max-w-5xl h-[85vh] flex flex-col shadow-lg overflow-hidden">
            <div class="flex items-center justify-between px-5 py-3 border-b border-mist">
              <p class="text-sm font-bold text-primary-dark flex items-center gap-1.5 min-w-0"><svg class="w-4 h-4 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z"/></svg><span class="truncate" :title="previewFile.name">{{ previewFile.name }}</span></p>
              <div class="flex items-center gap-4 flex-shrink-0">
                <a :href="previewFile.url" target="_blank" rel="noopener" class="text-xs font-semibold text-primary hover:underline">
                  Open in new tab
                </a>
                <button @click="closePreview" class="text-ink/50 hover:text-ink text-lg cursor-pointer">✕</button>
              </div>
            </div>
            <!-- Le navigateur affiche le PDF avec son lecteur intégré -->
            <iframe :src="previewFile.url" class="flex-1 w-full" title="PDF preview"></iframe>
          </div>
        </div>

      </main>
    </template>
  </MainLayout>
</template>