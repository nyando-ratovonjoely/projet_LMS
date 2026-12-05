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

// Pastille de statut (discrète, comme dans les autres listes)
const trainingDot = (code) => ({ PUBLISHED: 'bg-primary', DRAFT: 'bg-gold', ARCHIVED: 'bg-ink/30' }[code] || 'bg-ink/30')
const sessionDot = (code) => ({ PLANNED: 'bg-gold', IN_PROGRESS: 'bg-primary', COMPLETED: 'bg-ink/30', CANCELLED: 'bg-coral' }[code] || 'bg-ink/30')

// Formations et sessions : les 2 premières, puis « Show more » pour voir les autres
const PREVIEW_COUNT = 2
const showAllTrainings = ref(false)
const showAllSessions = ref(false)
const visibleTrainings = computed(() => (showAllTrainings.value ? trainings.value : trainings.value.slice(0, PREVIEW_COUNT)))
const visibleSessions = computed(() => (showAllSessions.value ? sessions.value : sessions.value.slice(0, PREVIEW_COUNT)))
</script>

<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <div v-if="loading" class="flex-1 flex items-center justify-center text-sm text-ink/50">
      Loading...
    </div>

    <!-- Formateur introuvable (404) -->
    <div v-else-if="notFound" class="flex-1 flex flex-col items-center justify-center gap-3 text-sm text-ink/50">
      Trainer not found.
      <RouterLink to="/trainers" class="text-xs font-semibold text-primary hover:underline">Back to trainers</RouterLink>
    </div>

    <!-- Autre erreur -->
    <div v-else-if="!trainer" class="flex-1 p-6 sm:p-10 max-w-5xl w-full mx-auto space-y-4">
      <div class="bg-coral/10 border border-coral/30 text-coral text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>
      <RouterLink to="/trainers" class="text-xs font-semibold text-primary hover:underline">Back to trainers</RouterLink>
    </div>

    <template v-else>
      <!-- Top Bar -->
      <header class="bg-gradient-to-r from-white via-white to-cream border-b border-mist sticky top-0 z-10 shadow-xs">
        <div class="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-6">
        <div class="flex items-center gap-4 mb-4">
          <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink hover:bg-cream">
            <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
          </button>
          <RouterLink to="/trainers" class="text-ink/70 hover:text-primary-dark text-xs font-semibold flex items-center gap-2 cursor-pointer">
            <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
            Back to trainers
          </RouterLink>
        </div>

        <div class="flex items-start justify-between gap-4">
          <div class="flex items-center gap-4 min-w-0">
            <!-- Avatar + pastille de statut (verte : actif, corail : inactif) -->
            <div class="relative flex-shrink-0" :title="trainer.active ? 'Active' : 'Inactive'">
              <div class="w-12 h-12 rounded-full bg-primary-dark/10 text-primary-dark font-bold flex items-center justify-center text-sm">{{ initials }}</div>
              <span :class="trainer.active ? 'bg-primary' : 'bg-coral'" class="absolute bottom-0 right-0 w-3.5 h-3.5 rounded-full ring-2 ring-white"></span>
              <span class="sr-only">{{ trainer.active ? 'Active' : 'Inactive' }}</span>
            </div>
            <div class="min-w-0">
              <h1 class="text-xl font-bold tracking-tight text-ink leading-snug">{{ trainer.firstName }} {{ trainer.lastName }}</h1>
              <p class="text-xs text-ink/50">
                {{ trainer.trainerTypeLabel }}<template v-if="trainer.salesforceEmployeeId"> · Salesforce</template> · {{ trainer.specialty }}
              </p>
            </div>
          </div>
          <RouterLink
            :to="`/trainers/${trainer.id}/edit`"
            title="Edit" aria-label="Edit"
            class="p-1 text-primary hover:text-primary-dark transition-colors cursor-pointer flex-shrink-0"
          >
            <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z"/></svg>
          </RouterLink>
        </div>
        </div>
      </header>

      <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-6">

        <!-- Informations : titre, puis les informations sur 3 colonnes -->
        <section class="bg-white rounded-lg border border-mist shadow-xs">
          <div class="px-6 py-4 border-b border-mist">
            <h2 class="text-sm font-semibold text-primary-dark">Information</h2>
          </div>
          <dl class="px-6 py-5 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-x-8 gap-y-5">
            <div>
              <dt class="text-[11px] text-ink/50">Email</dt>
              <dd class="mt-0.5 text-sm text-ink"><a :href="'mailto:' + trainer.email" class="text-primary-dark hover:underline break-all">{{ trainer.email }}</a></dd>
            </div>
            <div>
              <dt class="text-[11px] text-ink/50">Phone</dt>
              <dd class="mt-0.5 text-sm text-ink">{{ trainer.phone || '—' }}</dd>
            </div>
            <div>
              <dt class="text-[11px] text-ink/50">Country</dt>
              <dd class="mt-0.5 text-sm text-ink">{{ trainer.countryName }}</dd>
            </div>
            <div>
              <dt class="text-[11px] text-ink/50">Company</dt>
              <dd class="mt-0.5 text-sm text-ink">{{ isInternal && !trainer.companyName ? 'Spoon Consulting' : (trainer.companyName || '—') }}<span v-if="trainer.companyEmail" class="block text-[11px] text-ink/50">{{ trainer.companyEmail }}</span></dd>
            </div>
            <div v-if="isInternal">
              <dt class="text-[11px] text-ink/50">Salesforce ID</dt>
              <dd class="mt-0.5 text-sm text-ink">{{ trainer.salesforceEmployeeId || '—' }}</dd>
            </div>
            <div>
              <dt class="text-[11px] text-ink/50">Registered on</dt>
              <dd class="mt-0.5 text-sm text-ink">{{ formatDate(trainer.createdAt) }}</dd>
            </div>
          </dl>
        </section>

        <!-- Formations et sessions côte à côte : les 2 premières, puis « Show more » -->
        <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <section class="bg-white rounded-lg border border-mist shadow-xs px-6 py-5">
            <h2 class="text-sm font-semibold text-primary-dark">Trainings <span class="text-ink/40 font-normal">({{ trainings.length }})</span></h2>
            <p v-if="trainings.length === 0" class="mt-3 text-xs text-ink/40">This trainer is not assigned to any training yet.</p>
            <ul v-else class="mt-3 divide-y divide-mist">
              <li v-for="training in visibleTrainings" :key="training.id" class="py-3 flex items-start justify-between gap-3">
                <div class="min-w-0">
                  <RouterLink :to="`/formations/${training.id}`" :title="training.title" class="block text-sm text-primary-dark hover:underline truncate">{{ training.title }}</RouterLink>
                  <p class="text-[11px] text-ink/50">{{ training.categoryLabel }} · {{ training.numberOfDays }} {{ training.numberOfDays === 1 ? 'day' : 'days' }}</p>
                </div>
                <span class="inline-flex items-center gap-1.5 text-xs text-ink/60 flex-shrink-0"><span class="w-1.5 h-1.5 rounded-full" :class="trainingDot(training.statusCode)"></span>{{ training.statusLabel }}</span>
              </li>
            </ul>
            <button v-if="trainings.length > PREVIEW_COUNT" type="button" @click="showAllTrainings = !showAllTrainings" class="mt-3 text-xs font-semibold text-primary hover:text-primary-dark transition-colors cursor-pointer">
              {{ showAllTrainings ? 'Show less' : 'Show more (' + (trainings.length - PREVIEW_COUNT) + ')' }}
            </button>
          </section>

          <section class="bg-white rounded-lg border border-mist shadow-xs px-6 py-5">
            <h2 class="text-sm font-semibold text-primary-dark">Sessions <span class="text-ink/40 font-normal">({{ sessions.length }})</span></h2>
            <p v-if="sessions.length === 0" class="mt-3 text-xs text-ink/40">This trainer is not assigned to any session yet.</p>
            <ul v-else class="mt-3 divide-y divide-mist">
              <li v-for="session in visibleSessions" :key="session.id" class="py-3 flex items-start justify-between gap-3">
                <div class="min-w-0">
                  <p class="text-sm text-primary-dark truncate" :title="session.trainingTitle">{{ session.trainingTitle }}</p>
                  <p class="text-[11px] text-ink/50">{{ formatDate(session.startDate) }} → {{ formatDate(session.endDate) }} · {{ session.deliveryModeLabel }} · {{ sessionPlace(session) }}</p>
                </div>
                <span class="inline-flex items-center gap-1.5 text-xs text-ink/60 flex-shrink-0"><span class="w-1.5 h-1.5 rounded-full" :class="sessionDot(session.statusCode)"></span>{{ session.statusLabel }}</span>
              </li>
            </ul>
            <button v-if="sessions.length > PREVIEW_COUNT" type="button" @click="showAllSessions = !showAllSessions" class="mt-3 text-xs font-semibold text-primary hover:text-primary-dark transition-colors cursor-pointer">
              {{ showAllSessions ? 'Show less' : 'Show more (' + (sessions.length - PREVIEW_COUNT) + ')' }}
            </button>
          </section>
        </div>

      </main>
    </template>
  </MainLayout>
</template>
