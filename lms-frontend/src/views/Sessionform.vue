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
              Create New Session
            </h1>
            <p class="hidden sm:block text-xs font-normal text-[#252A29]/60">
              Schedule a batch for a published formation and optionally assign trainers
            </p>
          </div>
        </div>

        <button @click="$emit('navigate-back')" class="text-[#252A29]/70 hover:text-[#073F3B] px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-[#E7ECE8] hover:bg-[#F8F6F0] transition-all cursor-pointer">
          <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
          Back to Sessions
        </button>
      </header>

      <!-- Form Content -->
      <main class="p-6 sm:p-10 max-w-3xl w-full mx-auto space-y-6">

        <!-- STEP 1 - FORMATION -->
        <div class="bg-white p-6 sm:p-8 rounded-xl border border-[#E7ECE8] shadow-xs space-y-4">
          <div>
            <h2 class="text-sm font-bold text-[#073F3B] uppercase tracking-wider">1. Formation</h2>
            <p class="text-xs text-[#252A29]/50 mt-1">Only published formations can have scheduled sessions</p>
          </div>

          <div v-if="!selectedFormation">
            <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Search Formation *</label>
            <input
              v-model="formationSearchQuery"
              type="text"
              placeholder="Type a formation title to search..."
              class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"
            />

            <div v-if="formationSearchQuery.trim()" class="mt-2 border border-[#E7ECE8] rounded-lg divide-y divide-[#E7ECE8] max-h-56 overflow-y-auto">
              <div v-if="formationSearchResults.length === 0" class="p-3 text-xs text-[#252A29]/40 italic">
                No published formation matches "{{ formationSearchQuery }}".
              </div>
              <button
                v-for="f in formationSearchResults"
                :key="f.id"
                type="button"
                @click="selectFormation(f.id)"
                class="w-full text-left p-3 text-xs hover:bg-[#F8F6F0] transition-colors cursor-pointer"
              >
                <p class="font-semibold text-[#073F3B]">{{ f.title }}</p>
                <p class="text-[10px] text-[#252A29]/50 mt-0.5">{{ f.category }} · {{ formatEnum(f.mode) }}</p>
              </button>
            </div>

            <p v-if="publishedFormations.length === 0" class="text-xs text-[#D9684A] mt-2">
              No published formation available yet. Publish a formation first.
            </p>
          </div>

          <div v-else class="flex items-center justify-between bg-[#F8F6F0] border border-[#E7ECE8] rounded-lg p-3">
            <div>
              <p class="text-xs font-bold text-[#073F3B]">{{ selectedFormation.title }}</p>
              <p class="text-[10px] text-[#252A29]/50">{{ selectedFormation.category }}</p>
            </div>
            <button type="button" @click="clearFormation" class="text-xs font-bold text-[#16756F] hover:underline cursor-pointer">
              Change
            </button>
          </div>
        </div>

        <!-- STEP 2 - SESSION DETAILS -->
        <div class="bg-white p-6 sm:p-8 rounded-xl border border-[#E7ECE8] shadow-xs space-y-4">
          <div>
            <h2 class="text-sm font-bold text-[#073F3B] uppercase tracking-wider">2. Session Details</h2>
            <p class="text-xs text-[#252A29]/50 mt-1">Batch name is generated automatically from the start date</p>
          </div>

          <div v-if="form.startDate" class="inline-flex items-center gap-1.5 bg-[#F8F6F0] border border-[#E7ECE8] text-[#073F3B] text-xs font-bold px-3 py-1.5 rounded-lg">
            📅 {{ batchLabel }}
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Start Date *</label>
              <input v-model="form.startDate" type="date" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
            <div>
              <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">End Date *</label>
              <input v-model="form.endDate" type="date" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Mode *</label>
              <select v-model="form.mode" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
                <option value="FACE_TO_FACE">Face-to-Face</option>
                <option value="VIRTUAL">Virtual</option>
                <option value="HYBRID">Hybrid</option>
                <option value="ELEARNING">E-Learning</option>
              </select>
            </div>
            <div>
              <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Max Participants</label>
              <input v-model="form.maxParticipants" type="number" min="1" placeholder="e.g. 20" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
          </div>

          <div v-if="form.mode === 'HYBRID'">
            <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Meeting Link</label>
            <input v-model="form.meetingLink" type="url" placeholder="https://..." class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
          </div>

          <div v-if="form.mode === 'FACE_TO_FACE' || form.mode === 'HYBRID'" class="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2 border-t border-[#E7ECE8]">
            <div class="pt-4">
              <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Country *</label>
              <select v-model="form.country" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
                <option v-for="country in countryOptions" :key="country" :value="country">{{ country }}</option>
              </select>
            </div>
            <div class="pt-4">
              <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Room *</label>
              <select v-if="roomOptions.length" v-model="form.room" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
                <option value="">-- Select a room --</option>
                <option v-for="room in roomOptions" :key="room" :value="room">{{ room }}</option>
              </select>
              <input v-else v-model="form.room" type="text" placeholder="e.g. Main Conference Room" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
          </div>
        </div>

        <!-- STEP 3 - TRAINERS -->
        <div class="bg-white p-6 sm:p-8 rounded-xl border border-[#E7ECE8] shadow-xs space-y-4">
          <div>
            <h2 class="text-sm font-bold text-[#073F3B] uppercase tracking-wider">3. Assign Trainer(s)</h2>
            <p class="text-xs text-[#252A29]/50 mt-1">Optional — can also be assigned later from the session list</p>
          </div>

          <div v-if="!form.formationId" class="text-xs text-[#252A29]/40 italic">
            Select a formation first to see suggested trainers.
          </div>

          <template v-else>
            <div v-if="selectedTrainers.length" class="flex flex-wrap gap-2">
              <span v-for="trainer in selectedTrainers" :key="trainer.id" class="bg-[#073F3B] text-white text-xs font-semibold px-3 py-1.5 rounded-lg flex items-center gap-2">
                {{ trainer.firstName }} {{ trainer.lastName }}
                <button type="button" @click="removeTrainer(trainer.id)" class="text-white/60 hover:text-white cursor-pointer">&times;</button>
              </span>
            </div>

            <div v-if="availableTrainers.length === 0" class="text-xs text-[#252A29]/40 italic">
              All active trainers are already assigned to this session.
            </div>

            <div v-else class="flex flex-wrap gap-2 items-center">
              <button
                v-for="trainer in suggestedTrainers"
                :key="trainer.id"
                type="button"
                @click="addTrainer(trainer.id)"
                class="bg-[#F8F6F0] hover:bg-[#E7ECE8] text-[#073F3B] border border-[#E7ECE8] text-xs font-medium px-2.5 py-1.5 rounded-lg transition-all cursor-pointer flex items-center gap-1.5"
              >
                <span>+</span> {{ trainer.firstName }} {{ trainer.lastName }}
                <span class="text-[10px] text-[#252A29]/40">({{ trainer.trainerTypeLabel }})</span>
              </button>

              <button
                v-if="hasOtherTrainers"
                type="button"
                @click="isOthersSearchOpen = !isOthersSearchOpen"
                :class="isOthersSearchOpen ? 'bg-[#073F3B] text-white' : 'bg-white text-[#073F3B] border border-[#E7ECE8] hover:bg-[#F8F6F0]'"
                class="text-xs font-bold px-2.5 py-1.5 rounded-lg transition-all cursor-pointer"
              >
                {{ isOthersSearchOpen ? '← Close' : 'Others' }}
              </button>
            </div>

            <div v-if="isOthersSearchOpen" class="pt-2 border-t border-[#E7ECE8] space-y-2">
              <input
                v-model="othersSearchQuery"
                type="text"
                placeholder="Search a trainer by name or specialty..."
                class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"
              />
              <div v-if="filteredOtherTrainers.length === 0" class="text-xs text-[#252A29]/40 italic">
                No trainer matches your search.
              </div>
              <div v-else class="flex flex-wrap gap-2">
                <button
                  v-for="trainer in filteredOtherTrainers"
                  :key="trainer.id"
                  type="button"
                  @click="addTrainer(trainer.id)"
                  class="bg-[#F8F6F0] hover:bg-[#E7ECE8] text-[#073F3B] border border-[#E7ECE8] text-xs font-medium px-2.5 py-1.5 rounded-lg transition-all cursor-pointer flex items-center gap-1.5"
                >
                  <span>+</span> {{ trainer.firstName }} {{ trainer.lastName }}
                  <span class="text-[10px] text-[#252A29]/40">({{ trainer.trainerTypeLabel }})</span>
                </button>
              </div>
            </div>
          </template>
        </div>

        <!-- Actions -->
        <div class="flex items-center justify-end gap-3 pt-2 pb-8">
          <button type="button" @click="$emit('navigate-back')" class="px-6 py-3 text-xs font-semibold text-[#252A29]/60 hover:bg-[#F8F6F0] rounded-lg cursor-pointer">
            Cancel
          </button>
          <button
            type="button"
            @click="handleSubmit"
            :disabled="!canSubmit"
            :class="canSubmit ? 'bg-[#16756F] hover:bg-[#073F3B] cursor-pointer' : 'bg-[#16756F]/40 cursor-not-allowed'"
            class="text-white px-8 py-3 rounded-lg text-xs font-bold shadow-xs transition-all"
          >
            Create Session
          </button>
        </div>

      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import Sidebar from '../components/Sidebar.vue'

const props = defineProps({
  currentView: { type: String, default: 'session-form' },
  formations: { type: Array, required: true },
  trainers: { type: Array, required: true }
})

const emit = defineEmits(['navigate', 'navigate-back', 'create-session'])

const isCollapsed = ref(false)
const isMobileMenuOpen = ref(false)

const formatEnum = (value) => {
  if (!value) return ''
  return value.charAt(0) + value.slice(1).toLowerCase().replace(/_/g, ' ')
}

const publishedFormations = computed(() => props.formations.filter(f => f.status === 'PUBLISHED'))
const selectedFormation = computed(() => props.formations.find(f => f.id === form.value.formationId) || null)

const form = ref({
  formationId: null,
  startDate: '',
  endDate: '',
  mode: 'FACE_TO_FACE',
  maxParticipants: '',
  meetingLink: '',
  country: 'Mauritius',
  room: '',
  assignedTrainerIds: []
})

// --- Lieu (uniquement pour Face-to-Face / Hybrid) ---
const countryOptions = ['Mauritius', 'Madagascar', 'France', 'Kenya', 'South Africa']
const roomsByCountry = {
  Mauritius: ['Ebene Meeting Room A', 'Ebene Meeting Room B', 'Ebene Training Hall'],
  Madagascar: ['Antananarivo Room 1', 'Antananarivo Room 2']
}
const roomOptions = computed(() => roomsByCountry[form.value.country] || [])

// Réinitialise le lieu si on repasse en Virtual/E-Learning
watch(() => form.value.mode, (mode) => {
  if (mode !== 'FACE_TO_FACE' && mode !== 'HYBRID') {
    form.value.room = ''
  }
})

// Vide la salle si elle ne correspond plus à la liste du nouveau pays
watch(() => form.value.country, () => {
  form.value.room = ''
})

// --- Recherche de formation (pas de dropdown : il peut y avoir des centaines de formations) ---
const formationSearchQuery = ref('')

const formationSearchResults = computed(() => {
  const query = formationSearchQuery.value.toLowerCase().trim()
  if (!query) return publishedFormations.value.slice(0, 10)
  return publishedFormations.value.filter(f => f.title.toLowerCase().includes(query)).slice(0, 20)
})

const selectFormation = (formationId) => {
  form.value.formationId = formationId
  formationSearchQuery.value = ''
}

const clearFormation = () => {
  form.value.formationId = null
}

// Préremplissage Mode / Max Participants / formateurs déjà liés, tout reste modifiable ensuite
watch(() => form.value.formationId, (newId) => {
  const f = props.formations.find(x => x.id === newId)
  if (f) {
    form.value.mode = f.mode || 'FACE_TO_FACE'
    form.value.maxParticipants = f.maxParticipants || ''
    const linkedIds = f.assignedTrainerIds || []
    form.value.assignedTrainerIds = props.trainers.filter(t => linkedIds.includes(t.id) && t.isActive).map(t => t.id)
  }
})

const batchLabel = computed(() => form.value.startDate ? `Batch ${form.value.startDate}` : '')

const canSubmit = computed(() => !!form.value.formationId && !!form.value.startDate && !!form.value.endDate && !!form.value.mode)

// --- Trainers : mêmes suggestions (formateurs déjà liés à la formation en priorité) + recherche "Others" ---
const availableTrainers = computed(() => props.trainers.filter(t => t.isActive && !form.value.assignedTrainerIds.includes(t.id)))

const suggestedTrainers = computed(() => {
  if (!selectedFormation.value) return availableTrainers.value.slice(0, 3)
  const linkedIds = selectedFormation.value.assignedTrainerIds || []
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

const selectedTrainers = computed(() => props.trainers.filter(t => form.value.assignedTrainerIds.includes(t.id)))

const addTrainer = (trainerId) => {
  form.value.assignedTrainerIds.push(trainerId)
}
const removeTrainer = (trainerId) => {
  form.value.assignedTrainerIds = form.value.assignedTrainerIds.filter(id => id !== trainerId)
}

const handleSubmit = () => {
  if (!canSubmit.value) return

  const session = {
    id: Date.now(),
    label: batchLabel.value,
    startDate: form.value.startDate,
    endDate: form.value.endDate,
    mode: form.value.mode,
    maxParticipants: form.value.maxParticipants,
    meetingLink: form.value.meetingLink,
    country: (form.value.mode === 'FACE_TO_FACE' || form.value.mode === 'HYBRID') ? form.value.country : '',
    room: (form.value.mode === 'FACE_TO_FACE' || form.value.mode === 'HYBRID') ? form.value.room : '',
    assignedTrainerIds: [...form.value.assignedTrainerIds]
  }

  emit('create-session', { formationId: form.value.formationId, session })
  emit('navigate-back')
}
</script>