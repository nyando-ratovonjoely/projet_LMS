<script setup>
import { ref, computed, onMounted } from 'vue'
import MainLayout from '../../layouts/MainLayout.vue'
import { getErrorMessage } from '../../services/api'
import { getTrainerProfile } from '../../services/trainerService'

// Id du formateur, reçu de l'adresse /trainers/:id
const props = defineProps({
  id: { type: [String, Number], required: true }
})

// ----- Données de la page -----
const trainer = ref(null)      // informations (ligne de la vue v_trainer_list)
const trainings = ref([])      // ses formations
const sessions = ref([])       // ses sessions
const loading = ref(true)
const notFound = ref(false)
const errorMessage = ref('')

// Au chargement : toute la fiche en un seul appel
onMounted(async () => {
  try {
    const profile = await getTrainerProfile(props.id)
    trainer.value = profile.trainer
    trainings.value = profile.trainings
    sessions.value = profile.sessions
  } catch (error) {
    if (error.response?.status === 404) {
      notFound.value = true
    } else {
      errorMessage.value = getErrorMessage(error)
    }
  } finally {
    loading.value = false
  }
})

// ----- Affichage -----
const isInternal = computed(() => trainer.value?.trainerTypeCode === 'INTERNAL')
const initials = computed(() => trainer.value.firstName.charAt(0) + trainer.value.lastName.charAt(0))

// KPI : sessions à venir = PLANNED ou IN_PROGRESS
const upcomingCount = computed(() =>
  sessions.value.filter(s => s.statusCode === 'PLANNED' || s.statusCode === 'IN_PROGRESS').length
)

// Date lisible, dans le fuseau horaire de l'utilisateur
const formatDate = (date) => new Date(date).toLocaleDateString()

// Lieu d'une session : salle et pays, ou "Online"
const sessionPlace = (session) => {
  const parts = [session.roomName, session.countryName].filter(Boolean)
  return parts.length ? parts.join(', ') : 'Online'
}

// Couleur du badge d'une formation (comme dans le catalogue)
const trainingStatusClass = (code) => ({
  'bg-primary/10 text-primary border-primary/30': code === 'PUBLISHED',
  'bg-gold/15 text-gold-dark border-gold/30': code === 'DRAFT',
  'bg-coral/10 text-coral border-coral/30': code === 'ARCHIVED'
})

// Couleur du badge d'une session (comme dans la liste des sessions)
const sessionStatusClass = (code) => ({
  'bg-gold/15 text-gold-dark border-gold/30': code === 'PLANNED',
  'bg-primary/10 text-primary border-primary/30': code === 'IN_PROGRESS',
  'bg-ink/10 text-ink/60 border-ink/20': code === 'COMPLETED',
  'bg-coral/10 text-coral border-coral/30': code === 'CANCELLED'
})
</script>

<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <div v-if="loading" class="flex-1 flex items-center justify-center text-sm text-ink/50">
      Loading...
    </div>

    <!-- Formateur introuvable (404) -->
    <div v-else-if="notFound" class="flex-1 flex flex-col items-center justify-center gap-3 text-sm text-ink/50">
      Trainer not found.
      <RouterLink to="/trainers" class="text-xs font-semibold text-primary hover:underline">Back to Trainers</RouterLink>
    </div>

    <!-- Autre erreur -->
    <div v-else-if="!trainer" class="flex-1 p-6 sm:p-10 max-w-5xl w-full mx-auto space-y-4">
      <div class="bg-coral/10 border border-coral/30 text-coral text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>
      <RouterLink to="/trainers" class="text-xs font-semibold text-primary hover:underline">Back to Trainers</RouterLink>
    </div>

    <template v-else>
      <!-- Top Bar -->
      <header class="bg-white border-b border-mist sticky top-0 z-10 shadow-xs">
        <div class="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-6">
        <div class="flex items-center gap-4 mb-4">
          <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink hover:bg-cream">
            <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
          </button>
          <RouterLink to="/trainers" class="text-ink/70 hover:text-primary-dark text-xs font-semibold flex items-center gap-2 cursor-pointer">
            <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
            Back to Trainers
          </RouterLink>
        </div>

        <div class="flex flex-col sm:flex-row sm:items-start sm:justify-between gap-4">
          <div class="flex items-start gap-4 min-w-0">
            <div class="w-12 h-12 rounded-full bg-primary-dark/10 text-primary-dark font-bold flex items-center justify-center text-sm flex-shrink-0">
              {{ initials }}
            </div>
            <div class="min-w-0">
              <div class="flex items-center gap-2 flex-wrap">
                <span
                  :class="isInternal ? 'bg-primary/10 text-primary border-primary/20' : 'bg-gold/15 text-gold-dark border-gold/30'"
                  class="px-2.5 py-1 rounded-full text-[10px] font-bold border uppercase tracking-wider"
                >
                  {{ trainer.trainerTypeLabel }}
                </span>
                <span
                  :class="trainer.active ? 'bg-primary/10 text-primary border-primary/30' : 'bg-coral/10 text-coral border-coral/30'"
                  class="px-2.5 py-1 rounded-full text-[10px] font-bold border uppercase tracking-wider"
                >
                  {{ trainer.active ? 'Active' : 'Inactive' }}
                </span>
                <span
                  v-if="trainer.salesforceEmployeeId"
                  class="bg-cream text-primary-dark border border-mist px-2 py-0.5 rounded text-[10px] font-bold"
                >
                  Salesforce
                </span>
              </div>
              <h1 class="text-lg font-bold text-primary-dark leading-snug mt-1">{{ trainer.firstName }} {{ trainer.lastName }}</h1>
              <p class="text-xs text-ink/60 mt-1">{{ trainer.specialty }}</p>
            </div>
          </div>

          <div class="flex items-center gap-2 flex-shrink-0">
            <RouterLink
              :to="`/trainers/${trainer.id}/edit`"
              title="Edit" aria-label="Edit"
              class="w-9 h-9 flex items-center justify-center rounded-lg border border-mist text-ink/70 hover:text-primary-dark hover:bg-cream transition-all cursor-pointer"
            >
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z"/></svg>
            </RouterLink>
          </div>
        </div>
        </div>
      </header>

      <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-6">

        <!-- KPI -->
        <div class="grid grid-cols-1 sm:grid-cols-3 gap-5">
          <div class="bg-white p-5 rounded-xl border border-mist shadow-xs">
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Trainings</p>
            <p class="text-2xl font-extrabold text-primary-dark mt-1">{{ trainings.length }}</p>
          </div>
          <div class="bg-white p-5 rounded-xl border border-mist shadow-xs">
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Sessions</p>
            <p class="text-2xl font-extrabold text-primary mt-1">{{ sessions.length }}</p>
          </div>
          <div class="bg-white p-5 rounded-xl border border-mist shadow-xs">
            <p class="text-[11px] font-bold uppercase tracking-wider text-ink/50">Upcoming Sessions</p>
            <p class="text-2xl font-extrabold text-gold mt-1">{{ upcomingCount }}</p>
          </div>
        </div>

        <!-- Informations -->
        <div class="bg-white p-6 sm:p-8 rounded-xl border border-mist shadow-xs space-y-4">
          <h2 class="text-[11px] font-bold text-primary-dark uppercase tracking-wider">Information</h2>
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-5">
            <div>
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Email</p>
              <p class="text-xs font-semibold text-primary-dark break-all">{{ trainer.email }}</p>
            </div>
            <div>
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Phone</p>
              <p class="text-xs font-semibold text-primary-dark">{{ trainer.phone || '—' }}</p>
            </div>
            <div>
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Country</p>
              <p class="text-xs font-semibold text-primary-dark">{{ trainer.countryName }}</p>
            </div>
            <div>
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Company</p>
              <p v-if="isInternal && !trainer.companyName" class="text-xs font-semibold text-primary-dark">Spoon Consulting</p>
              <template v-else>
                <p class="text-xs font-semibold text-primary-dark">{{ trainer.companyName || '—' }}</p>
                <p v-if="trainer.companyEmail" class="text-[10px] text-ink/50">{{ trainer.companyEmail }}</p>
              </template>
            </div>
            <div>
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Specialty</p>
              <p class="text-xs font-semibold text-primary-dark">{{ trainer.specialty }}</p>
            </div>
            <div v-if="isInternal">
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Salesforce ID</p>
              <p class="text-xs font-semibold text-primary-dark">{{ trainer.salesforceEmployeeId || '—' }}</p>
            </div>
            <div>
              <p class="text-[10px] font-bold text-ink/50 uppercase tracking-wider mb-1">Registered On</p>
              <p class="text-xs font-semibold text-primary-dark">{{ formatDate(trainer.createdAt) }}</p>
            </div>
          </div>
        </div>

        <!-- Formations -->
        <div class="bg-white p-6 sm:p-8 rounded-xl border border-mist shadow-xs space-y-4">
          <h2 class="text-[11px] font-bold text-primary-dark uppercase tracking-wider">Trainings ({{ trainings.length }})</h2>
          <p v-if="trainings.length === 0" class="text-xs text-ink/40">This trainer is not assigned to any training yet.</p>
          <div v-else class="divide-y divide-mist">
            <div v-for="training in trainings" :key="training.id" class="py-3 flex items-center justify-between gap-3">
              <div class="min-w-0">
                <RouterLink :to="`/formations/${training.id}`" :title="training.title" class="text-xs font-semibold text-primary-dark hover:underline truncate block">
                  {{ training.title }}
                </RouterLink>
                <p class="text-[11px] text-ink/50">{{ training.categoryLabel }} · {{ training.numberOfDays }} {{ training.numberOfDays === 1 ? 'day' : 'days' }}</p>
              </div>
              <span :class="trainingStatusClass(training.statusCode)" class="px-2.5 py-1 rounded-full text-[10px] font-bold border flex-shrink-0">
                {{ training.statusLabel }}
              </span>
            </div>
          </div>
        </div>

        <!-- Sessions -->
        <div class="bg-white p-6 sm:p-8 rounded-xl border border-mist shadow-xs space-y-4">
          <h2 class="text-[11px] font-bold text-primary-dark uppercase tracking-wider">Sessions ({{ sessions.length }})</h2>
          <p v-if="sessions.length === 0" class="text-xs text-ink/40">This trainer is not assigned to any session yet.</p>
          <div v-else class="divide-y divide-mist">
            <div v-for="session in sessions" :key="session.id" class="py-3 flex items-center justify-between gap-3">
              <div class="min-w-0">
                <p class="text-xs font-semibold text-primary-dark truncate" :title="session.trainingTitle">{{ session.trainingTitle }}</p>
                <p class="text-[11px] text-ink/50">
                  {{ formatDate(session.startDate) }} → {{ formatDate(session.endDate) }}
                  · {{ session.deliveryModeLabel }} · {{ sessionPlace(session) }}
                </p>
              </div>
              <span :class="sessionStatusClass(session.statusCode)" class="px-2.5 py-1 rounded-full text-[10px] font-bold border flex-shrink-0">
                {{ session.statusLabel }}
              </span>
            </div>
          </div>
        </div>

      </main>
    </template>
  </MainLayout>
</template>
