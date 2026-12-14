<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import MainLayout from '../../layouts/MainLayout.vue'
import { showToast } from '../../components/Toast.vue'
import { getErrorMessage, getFieldErrors } from '../../services/api'
import { getTrainings, getTraining } from '../../services/trainingService'
import { getTrainers } from '../../services/trainerService'
import { getReferences, getCountries, getRooms } from '../../services/referenceService'
import { createSession, getSession, updateSession } from '../../services/sessionService'

const route = useRoute()
const router = useRouter()

// Création ou modification ? (il y a un id dans l'adresse en modification)
const isEditMode = computed(() => !!route.params.id)

// ----- Données venant de l'API -----
const formations = ref([])
const trainers = ref([])
const deliveryModes = ref([])
const countries = ref([])
const rooms = ref([])
const selectedFormation = ref(null)   // détail de la formation choisie

const errorMessage = ref('')
const fieldErrors = ref({})
const successMessage = ref('')
const saving = ref(false)

// ----- Formulaire -----
const emptyForm = () => ({
  trainingId: null,
  startDate: '',
  endDate: '',
  deliveryModeId: null,
  maxParticipants: '',
  meetingLink: '',
  countryId: null,
  roomId: null,
  trainerIds: []
})
const form = ref(emptyForm())

// ----- Chargement -----
onMounted(async () => {
  try {
    formations.value = await getTrainings()
    trainers.value = await getTrainers()
    const references = await getReferences()
    deliveryModes.value = references.deliveryModes
    countries.value = await getCountries()
    rooms.value = await getRooms()

    if (isEditMode.value) {
      const session = await getSession(route.params.id)
      fillForm(session)
      selectedFormation.value = await getTraining(session.trainingId)
    } else if (route.query.trainingId) {
      // Venue de la page d'une formation (/sessions/new?trainingId=5) : formation déjà choisie
      await selectFormation(Number(route.query.trainingId))
    }
    if (!isEditMode.value) fillDemoSession()   // PRÉSENTATION : supprimer cette ligne après la soutenance
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
})

// Remplit le formulaire avec une session existante (API → formulaire)
const fillForm = (session) => {
  form.value = {
    trainingId: session.trainingId,
    startDate: session.startDate,
    endDate: session.endDate,
    deliveryModeId: session.deliveryModeId,
    maxParticipants: session.maxParticipants ?? '',
    meetingLink: session.meetingLink || '',
    countryId: session.countryId,
    roomId: session.roomId,
    trainerIds: [...session.trainerIds]
  }
}

// PRÉSENTATION : pré-remplit une session d'un jour, le 5 janvier, en présentiel à Antananarivo.
// La formation et les formateurs sont choisis à la main. Aucun id écrit en dur (codes et noms).
const fillDemoSession = () => {
  const madagascar = countries.value.find(c => c.abbreviation === 'MG')
  const room = rooms.value.find(r => r.name === 'Antananarivo Meeting Room')

  form.value.startDate = '2027-01-05'
  form.value.endDate = '2027-01-05'   // 1 jour : même date de début et de fin
  form.value.deliveryModeId = deliveryModes.value.find(m => m.code === 'FACE_TO_FACE')?.id ?? null
  form.value.maxParticipants = 10
  form.value.countryId = madagascar ? madagascar.id : null
  form.value.roomId = room ? room.id : null
}

// Code du mode choisi (FACE_TO_FACE, VIRTUAL, HYBRID, ELEARNING)
const modeCode = computed(() => deliveryModes.value.find(m => m.id === form.value.deliveryModeId)?.code ?? '')

// Présentiel ou hybride → lieu ; virtuel ou hybride → lien
const needsVenue = computed(() => modeCode.value === 'FACE_TO_FACE' || modeCode.value === 'HYBRID')
const needsLink = computed(() => modeCode.value === 'VIRTUAL' || modeCode.value === 'HYBRID')

// ----- Lieu -----

// Pays qui ont au moins une salle
const venueCountries = computed(() =>
  countries.value.filter(c => rooms.value.some(r => r.countryId === c.id))
)

// Salles du pays choisi
const roomOptions = computed(() => rooms.value.filter(r => r.countryId === form.value.countryId))

// Changement de pays → on vide la salle seulement si elle n'est pas dans ce pays
watch(() => form.value.countryId, () => {
  if (!roomOptions.value.some(r => r.id === form.value.roomId)) {
    form.value.roomId = null
  }
})

// ----- Recherche de la formation (création seulement) -----
const formationSearchQuery = ref('')

const publishedFormations = computed(() => formations.value.filter(f => f.statusCode === 'PUBLISHED'))

const formationSearchResults = computed(() => {
  const query = formationSearchQuery.value.toLowerCase().trim()
  if (!query) return publishedFormations.value.slice(0, 10)
  return publishedFormations.value.filter(f => f.title.toLowerCase().includes(query)).slice(0, 20)
})

// Choix d'une formation : on charge son détail pour pré-remplir le formulaire (tout reste modifiable)
const selectFormation = async (trainingId) => {
  errorMessage.value = ''
  try {
    const training = await getTraining(trainingId)
    selectedFormation.value = training
    form.value.trainingId = trainingId
    form.value.deliveryModeId = training.deliveryModeId
    form.value.maxParticipants = training.maxParticipants ?? ''
    form.value.trainerIds = trainers.value
      .filter(t => training.trainerIds.includes(t.id) && t.active)
      .map(t => t.id)
    formationSearchQuery.value = ''
    if (!isEditMode.value) fillDemoSession()   // PRÉSENTATION : garde 10 places (sinon celles de la formation)
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

const clearFormation = () => {
  selectedFormation.value = null
  form.value.trainingId = null
  form.value.trainerIds = []
}

// Libellé de la catégorie de la formation choisie (pris dans le catalogue)
const selectedFormationCategory = computed(() =>
  formations.value.find(f => f.id === form.value.trainingId)?.categoryLabel ?? ''
)

// Nom de session calculé (non enregistré)
const batchLabel = computed(() => (form.value.startDate ? `Batch ${form.value.startDate}` : ''))

// Bouton actif seulement si les champs obligatoires sont remplis
const canSubmit = computed(() =>
  !!form.value.trainingId && !!form.value.startDate && !!form.value.endDate && !!form.value.deliveryModeId &&
  (!needsVenue.value || (!!form.value.countryId && !!form.value.roomId)) &&
  (!needsLink.value || !!form.value.meetingLink.trim())
)

// ----- Formateurs : ceux de la formation d'abord, puis "Others" avec recherche -----
const availableTrainers = computed(() =>
  trainers.value.filter(t => t.active && !form.value.trainerIds.includes(t.id))
)

const suggestedTrainers = computed(() => {
  const linkedIds = selectedFormation.value ? selectedFormation.value.trainerIds : []
  const linked = availableTrainers.value.filter(t => linkedIds.includes(t.id))
  const others = availableTrainers.value.filter(t => !linkedIds.includes(t.id))
  return [...linked, ...others].slice(0, 3)
})

const hasOtherTrainers = computed(() => availableTrainers.value.length > suggestedTrainers.value.length)

const isOthersSearchOpen = ref(false)
const othersSearchQuery = ref('')

const filteredOtherTrainers = computed(() => {
  const suggestedIds = suggestedTrainers.value.map(t => t.id)
  const rest = availableTrainers.value.filter(t => !suggestedIds.includes(t.id))
  const query = othersSearchQuery.value.toLowerCase().trim()
  if (!query) return rest
  return rest.filter(t =>
    `${t.firstName} ${t.lastName}`.toLowerCase().includes(query) ||
    (t.specialty && t.specialty.toLowerCase().includes(query))
  )
})

const selectedTrainers = computed(() => trainers.value.filter(t => form.value.trainerIds.includes(t.id)))

const addTrainer = (trainerId) => form.value.trainerIds.push(trainerId)
const removeTrainer = (trainerId) => {
  form.value.trainerIds = form.value.trainerIds.filter(id => id !== trainerId)
}

// ----- Enregistrement -----

// Transforme le formulaire en données attendues par l'API (SessionRequest)
const buildRequest = () => ({
  trainingId: form.value.trainingId,
  startDate: form.value.startDate,
  endDate: form.value.endDate,
  deliveryModeId: form.value.deliveryModeId,
  maxParticipants: form.value.maxParticipants === '' ? null : Number(form.value.maxParticipants),
  meetingLink: needsLink.value ? form.value.meetingLink : null,
  countryId: needsVenue.value ? form.value.countryId : null,
  roomId: needsVenue.value ? form.value.roomId : null,
  trainerIds: form.value.trainerIds
})

const handleSubmit = async () => {
  if (!canSubmit.value) return
  errorMessage.value = ''
  fieldErrors.value = {}
  successMessage.value = ''
  saving.value = true
  try {
    if (isEditMode.value) {
      // Modification : retour à la liste des sessions
      await updateSession(route.params.id, buildRequest())
      showToast('Session saved.')
      router.push('/sessions')
      return
    }
    const id = await createSession(buildRequest())
    showToast(`Session created as PLANNED (id ${id}) — ${batchLabel.value}.`)
    form.value = emptyForm()
    selectedFormation.value = null
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
    fieldErrors.value = getFieldErrors(error)
  } finally {
    saving.value = false
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
}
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
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z"/></svg>
        </div>
        <div class="space-y-0.5">
          <h1 class="text-xl font-bold tracking-tight text-ink leading-tight">
              {{ isEditMode ? 'Edit session' : 'Add session' }}
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/50">
            A session of a published training
          </p>
        </div>
      </div>

      <RouterLink to="/sessions" class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-colors cursor-pointer">
        <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
        Back to sessions
      </RouterLink>
      </div>
    </header>

    <!-- Form Content -->
    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-6">

      <!-- Messages -->
      <div v-if="errorMessage" class="sticky top-[calc(4.5rem+1px)] z-[5] bg-white border border-coral/40 border-l-4 border-l-coral text-coral shadow-sm text-xs font-semibold rounded-lg p-4">
        <p>{{ errorMessage }}</p>
        <ul v-if="Object.keys(fieldErrors).length > 0" class="mt-2 list-disc pl-5 font-normal space-y-0.5">
          <template v-for="(message, field) in fieldErrors" :key="field"><li v-if="!['startDate', 'endDate', 'deliveryModeId', 'maxParticipants', 'meetingLink', 'countryId', 'roomId'].includes(field)">{{ message }}</li></template>
        </ul>
      </div>

      <!-- ÉTAPE 1 : FORMATION -->
      <div class="bg-white p-6 sm:p-8 rounded-lg border border-mist shadow-xs space-y-4">
        <div>
          <h2 class="text-sm font-semibold text-primary-dark">1. Training</h2>
          <p class="text-xs text-ink/50 mt-1">Only published trainings can have scheduled sessions</p>
        </div>

        <div v-if="!selectedFormation">
          <label class="block text-xs font-semibold text-primary-dark mb-1">Search training <span class="text-coral">*</span></label>
          <input
            v-model="formationSearchQuery"
            type="text"
            placeholder="Type a training title to search..."
            class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"
          />

          <div v-if="formationSearchQuery.trim()" class="mt-2 border border-mist rounded-lg divide-y divide-mist max-h-56 overflow-y-auto">
            <div v-if="formationSearchResults.length === 0" class="p-3 text-xs text-ink/40 italic">
              No published training matches "{{ formationSearchQuery }}".
            </div>
            <button
              v-for="f in formationSearchResults"
              :key="f.id"
              type="button"
              @click="selectFormation(f.id)"
              class="w-full text-left p-3 text-xs hover:bg-cream transition-colors cursor-pointer"
            >
              <p class="font-semibold text-primary-dark">{{ f.title }}</p>
              <p class="text-[11px] text-ink/50 mt-0.5">{{ f.categoryLabel }} · {{ f.deliveryModeLabel }}</p>
            </button>
          </div>

          <p v-if="publishedFormations.length === 0" class="text-xs text-coral mt-2">
            No published training available yet. Publish a training first.
          </p>
        </div>

        <div v-else class="flex items-center justify-between bg-cream border border-mist rounded-lg p-3">
          <div>
            <p class="text-xs font-bold text-primary-dark">{{ selectedFormation.title }}</p>
            <p class="text-[11px] text-ink/50">{{ selectedFormationCategory }}</p>
          </div>
          <button v-if="!isEditMode" type="button" @click="clearFormation" class="text-xs font-bold text-primary hover:underline cursor-pointer">
            Change
          </button>
        </div>
      </div>

      <!-- ÉTAPE 2 : DÉTAILS DE LA SESSION -->
      <div class="bg-white p-6 sm:p-8 rounded-lg border border-mist shadow-xs space-y-4">
        <div>
          <h2 class="text-sm font-semibold text-primary-dark">2. Session details</h2>
          <p class="text-xs text-ink/50 mt-1">Batch name is generated automatically from the start date</p>
        </div>

        <div v-if="form.startDate" class="inline-flex items-center gap-1.5 bg-cream border border-mist text-primary-dark text-xs font-bold px-3 py-1.5 rounded-lg">
          <svg class="w-4 h-4 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z"/></svg> {{ batchLabel }}
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label class="block text-xs font-semibold text-primary-dark mb-1">Start date <span class="text-coral">*</span></label>
            <input v-model="form.startDate" type="date" class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
            <p v-if="fieldErrors.startDate" class="text-[11px] text-coral mt-1">{{ fieldErrors.startDate }}</p>
          </div>
          <div>
            <label class="block text-xs font-semibold text-primary-dark mb-1">End date <span class="text-coral">*</span></label>
            <input v-model="form.endDate" type="date" :min="form.startDate" class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
            <p v-if="fieldErrors.endDate" class="text-[11px] text-coral mt-1">{{ fieldErrors.endDate }}</p>
          </div>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label class="block text-xs font-semibold text-primary-dark mb-1">Mode <span class="text-coral">*</span></label>
            <select v-model="form.deliveryModeId" class="w-full border border-mist rounded-md p-3 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none">
              <option :value="null">-- Select --</option>
              <option v-for="m in deliveryModes" :key="m.id" :value="m.id">{{ m.label }}</option>
            </select>
            <p v-if="fieldErrors.deliveryModeId" class="text-[11px] text-coral mt-1">{{ fieldErrors.deliveryModeId }}</p>
          </div>
          <div>
            <label class="block text-xs font-semibold text-primary-dark mb-1">Max participants</label>
            <input v-model="form.maxParticipants" type="number" min="1" placeholder="e.g. 20" class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
            <p v-if="fieldErrors.maxParticipants" class="text-[11px] text-coral mt-1">{{ fieldErrors.maxParticipants }}</p>
          </div>
        </div>

        <!-- Lien : virtuel ou hybride -->
        <div v-if="needsLink">
          <label class="block text-xs font-semibold text-primary-dark mb-1">Meeting link <span class="text-coral">*</span></label>
          <input v-model="form.meetingLink" type="url" placeholder="https://..." class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
          <p v-if="fieldErrors.meetingLink" class="text-[11px] text-coral mt-1">{{ fieldErrors.meetingLink }}</p>
        </div>

        <!-- Lieu : présentiel ou hybride -->
        <div v-if="needsVenue" class="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2 border-t border-mist">
          <div class="pt-4">
            <label class="block text-xs font-semibold text-primary-dark mb-1">Country <span class="text-coral">*</span></label>
            <select v-model="form.countryId" class="w-full border border-mist rounded-md p-3 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none">
              <option :value="null">-- Select a country --</option>
              <option v-for="c in venueCountries" :key="c.id" :value="c.id">{{ c.name }}</option>
            </select>
            <p v-if="fieldErrors.countryId" class="text-[11px] text-coral mt-1">{{ fieldErrors.countryId }}</p>
          </div>
          <div class="pt-4">
            <label class="block text-xs font-semibold text-primary-dark mb-1">Room <span class="text-coral">*</span></label>
            <select v-model="form.roomId" :disabled="!form.countryId" class="w-full border border-mist rounded-md p-3 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none disabled:bg-cream">
              <option :value="null">-- Select a room --</option>
              <option v-for="room in roomOptions" :key="room.id" :value="room.id">
                {{ room.name }}{{ room.capacity ? ` (${room.capacity} ${room.capacity === 1 ? 'seat' : 'seats'})` : '' }}
              </option>
            </select>
            <p v-if="fieldErrors.roomId" class="text-[11px] text-coral mt-1">{{ fieldErrors.roomId }}</p>
          </div>
        </div>
      </div>

      <!-- ÉTAPE 3 : FORMATEURS -->
      <div class="bg-white p-6 sm:p-8 rounded-lg border border-mist shadow-xs space-y-4">
        <div>
          <h2 class="text-sm font-semibold text-primary-dark">3. Assign trainer(s)</h2>
          <p class="text-xs text-ink/50 mt-1">Optional — can also be assigned later from the session list</p>
        </div>

        <div v-if="!form.trainingId" class="text-xs text-ink/40 italic">
          Select a training first to see suggested trainers.
        </div>

        <template v-else>
          <div v-if="selectedTrainers.length" class="flex flex-wrap gap-2">
            <span v-for="trainer in selectedTrainers" :key="trainer.id" class="bg-primary-dark text-white text-xs font-semibold px-3 py-1.5 rounded-lg flex items-center gap-2">
              {{ trainer.firstName }} {{ trainer.lastName }}
              <button type="button" @click="removeTrainer(trainer.id)" class="text-white/60 hover:text-white cursor-pointer">&times;</button>
            </span>
          </div>

          <div v-if="availableTrainers.length === 0" class="text-xs text-ink/40 italic">
            All active trainers are already assigned to this session.
          </div>

          <div v-else class="flex flex-wrap gap-2 items-center">
            <button
              v-for="trainer in suggestedTrainers"
              :key="trainer.id"
              type="button"
              @click="addTrainer(trainer.id)"
              class="bg-cream hover:bg-mist text-primary-dark border border-mist text-xs font-medium px-2.5 py-1.5 rounded-lg transition-colors cursor-pointer flex items-center gap-1.5"
            >
              <span>+</span> {{ trainer.firstName }} {{ trainer.lastName }}
              <span class="text-[11px] text-ink/40">({{ trainer.trainerTypeLabel }})</span>
            </button>

            <button
              v-if="hasOtherTrainers"
              type="button"
              @click="isOthersSearchOpen = !isOthersSearchOpen"
              :class="isOthersSearchOpen ? 'bg-primary-dark text-white' : 'bg-white text-primary-dark border border-mist hover:bg-cream'"
              class="text-xs font-bold px-2.5 py-1.5 rounded-lg transition-colors cursor-pointer"
            >
              {{ isOthersSearchOpen ? '← Close' : 'Others' }}
            </button>
          </div>

          <div v-if="isOthersSearchOpen" class="pt-2 border-t border-mist space-y-2">
            <input
              v-model="othersSearchQuery"
              type="text"
              placeholder="Search a trainer by name or specialty..."
              class="w-full border border-mist rounded-md p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"
            />
            <div v-if="filteredOtherTrainers.length === 0" class="text-xs text-ink/40 italic">
              No trainer matches your search.
            </div>
            <div v-else class="flex flex-wrap gap-2">
              <button
                v-for="trainer in filteredOtherTrainers"
                :key="trainer.id"
                type="button"
                @click="addTrainer(trainer.id)"
                class="bg-cream hover:bg-mist text-primary-dark border border-mist text-xs font-medium px-2.5 py-1.5 rounded-lg transition-colors cursor-pointer flex items-center gap-1.5"
              >
                <span>+</span> {{ trainer.firstName }} {{ trainer.lastName }}
                <span class="text-[11px] text-ink/40">({{ trainer.trainerTypeLabel }})</span>
              </button>
            </div>
          </div>
        </template>
      </div>

      <!-- Actions -->
      <div class="flex items-center justify-end gap-3 pt-2 pb-8">
        <RouterLink to="/sessions" class="px-6 py-3 text-xs font-semibold text-ink/60 hover:bg-cream rounded-lg cursor-pointer">
          Cancel
        </RouterLink>
        <button
          type="button"
          @click="handleSubmit"
          :disabled="!canSubmit || saving"
          :class="canSubmit && !saving ? 'bg-primary hover:bg-primary-dark cursor-pointer' : 'bg-primary/40 cursor-not-allowed'"
          class="text-white px-8 py-3 rounded-lg text-xs font-bold shadow-xs transition-colors"
        >
          {{ saving ? 'Saving...' : 'Save' }}        </button>
      </div>

    </main>
  </MainLayout>
</template>