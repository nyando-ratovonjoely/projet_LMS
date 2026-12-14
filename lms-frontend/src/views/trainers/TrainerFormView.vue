<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import MainLayout from '../../layouts/MainLayout.vue'
import { showToast } from '../../components/Toast.vue'
import { getErrorMessage, getFieldErrors } from '../../services/api'
import {
  getTrainer, createExternalTrainer, updateExternalTrainer, updateInternalTrainer
} from '../../services/trainerService'
import { getCompanies } from '../../services/companyService'
import { getCountries, getReferences } from '../../services/referenceService'

const route = useRoute()
const router = useRouter()

// Création ou modification ? (il y a un id dans l'adresse en modification)
const isEditMode = computed(() => !!route.params.id)

// ----- Données de la page -----
const countries = ref([])
const companies = ref([])
const currentCompanyId = ref(null)    // entreprise actuelle du formateur (modification)

const form = ref({
  firstName: '',
  lastName: '',
  email: '',
  phoneNumber: '',
  countryId: null,
  companyId: null,
  specialty: ''
})

const errorMessage = ref('')
const fieldErrors = ref({})
const saving = ref(false)

// ----- Formateur interne déjà enregistré (modification) : seule la spécialité change -----
const isInternalTrainer = ref(false)    // modification : le formateur est-il interne ?
const internalTrainer = ref(null)       // modification : le formateur interne tel que reçu de l'API

// Nom du pays d'un formateur (affichage en lecture seule)
const countryName = computed(() => selectedCountry.value?.name || '—')

// Pays choisi → son indicatif téléphonique
const selectedCountry = computed(() => countries.value.find(c => c.id === form.value.countryId))
const currentPhoneCode = computed(() => selectedCountry.value?.phoneCode || '')

// Entreprises proposées : les actives, + l'entreprise actuelle du formateur (même désactivée)
const companyOptions = computed(() =>
  companies.value.filter(c => c.active || c.id === currentCompanyId.value)
)

// ----- Chargement -----
onMounted(async () => {
  try {
    countries.value = await getCountries()
    companies.value = await getCompanies()
    if (isEditMode.value) {
      const trainer = await getTrainer(route.params.id)
      // Interne ou externe ? (id du type INTERNAL lu dans les références, jamais en dur)
      const references = await getReferences()
      const internalType = references.trainerTypes.find(t => t.code === 'INTERNAL')
      isInternalTrainer.value = !!internalType && trainer.trainerTypeId === internalType.id
      internalTrainer.value = isInternalTrainer.value ? trainer : null
      fillForm(trainer)
    } else {
      const mauritius = countries.value.find(c => c.abbreviation === 'MU')
      form.value.countryId = mauritius ? mauritius.id : countries.value[0]?.id
      fillDemoTrainer()   // PRÉSENTATION : supprimer cette ligne après la soutenance
    }
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
})

// Remplit le formulaire avec un formateur existant
const fillForm = (trainer) => {
  // On retire l'indicatif du téléphone ("+261 34 12 345 67" → "34 12 345 67")
  const country = countries.value.find(c => c.id === trainer.countryId)
  const code = country ? country.phoneCode : ''
  let phoneNumber = trainer.phone || ''
  if (code && phoneNumber.startsWith(code)) {
    phoneNumber = phoneNumber.slice(code.length).trim()
  }

  form.value = {
    firstName: trainer.firstName,
    lastName: trainer.lastName,
    email: trainer.email,
    phoneNumber,
    countryId: trainer.countryId,
    companyId: trainer.companyId,
    specialty: trainer.specialty
  }
  currentCompanyId.value = trainer.companyId
}

// PRÉSENTATION : pré-remplit le formulaire du formateur externe avec un formateur de démonstration.
// Le pays est retrouvé par son code (aucun id écrit en dur) ; l'entreprise est choisie à la main.
const fillDemoTrainer = () => {
  const madagascar = countries.value.find(c => c.abbreviation === 'MG')

  form.value = {
    firstName: 'Jean',
    lastName: 'Randria',
    email: 'jean.randria@mahajanga-tech.mg',
    phoneNumber: '34 56 789 01',   // l'indicatif +261 est ajouté à l'enregistrement
    countryId: madagascar ? madagascar.id : form.value.countryId,
    companyId: null,   // choisie à la main pendant la démo
    specialty: 'Salesforce Flow & Automation'
  }
}

// ----- Enregistrement -----

// Transforme le formulaire en données attendues par l'API (ExternalTrainerRequest)
const buildRequest = () => {
  const phone = form.value.phoneNumber
    ? `${currentPhoneCode.value} ${form.value.phoneNumber}`.trim()
    : null

  return {
    firstName: form.value.firstName,
    lastName: form.value.lastName,
    email: form.value.email,
    phone,
    countryId: form.value.countryId,
    companyId: form.value.companyId,
    specialty: form.value.specialty
  }
}

const handleSubmit = async () => {
  errorMessage.value = ''
  fieldErrors.value = {}
  saving.value = true
  try {
    if (isEditMode.value && isInternalTrainer.value) {
      // Interne : seule la spécialité est modifiable dans le LMS
      await updateInternalTrainer(route.params.id, { specialty: form.value.specialty })
    } else if (isEditMode.value) {
      await updateExternalTrainer(route.params.id, buildRequest())
    } else {
      await createExternalTrainer(buildRequest())
    }
    showToast('Trainer saved.')
    router.push('/trainers')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
    fieldErrors.value = getFieldErrors(error)
  } finally {
    saving.value = false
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
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17 20h5v-2a3 3 0 00-5.356-1.857M17 20H7m10 0v-2c0-.656-.126-1.283-.356-1.857M7 20H2v-2a3 3 0 015.356-1.857M7 20v-2c0-.656.126-1.283.356-1.857m0 0a5.002 5.002 0 019.288 0M15 7a3 3 0 11-6 0 3 3 0 016 0zm6 3a2 2 0 11-4 0 2 2 0 014 0zM7 10a2 2 0 11-4 0 2 2 0 014 0z"/></svg>
        </div>
        <div class="space-y-0.5">
          <h1 class="text-xl font-bold tracking-tight text-ink leading-tight">
            {{ !isEditMode ? 'Add trainer' : (isInternalTrainer ? 'Edit internal trainer' : 'Edit external trainer') }}
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/50">
            {{ !isEditMode ? 'Trainer from a partner company' : (isInternalTrainer ? 'Only the specialty can be changed' : 'Trainer details') }}
          </p>
        </div>
      </div>

      <RouterLink
        to="/trainers"
        class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-colors cursor-pointer"
      >
        <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
        Back to trainers
      </RouterLink>
      </div>
    </header>

    <!-- Form Content -->
    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pt-4 pb-6 sm:pt-5 sm:pb-8 space-y-4">

      <!-- Message d'erreur -->
      <div v-if="errorMessage" class="sticky top-[calc(4.5rem+1px)] z-[5] bg-white border border-coral/40 border-l-4 border-l-coral text-coral shadow-sm text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>

      <form @submit.prevent="handleSubmit" class="space-y-4">

        <!-- MODIFICATION d'un formateur interne (déjà enregistré) : seule la spécialité est modifiable -->
        <div v-if="isEditMode && isInternalTrainer && internalTrainer" class="bg-white p-6 sm:p-8 rounded-lg border border-mist shadow-xs space-y-6">
          <div class="flex items-start justify-between gap-3">
            <div>
              <h2 class="text-sm font-semibold text-primary-dark">Profile information (Internal employee)</h2>
              <p class="text-xs text-ink/50 mt-1">Personal information cannot be changed here</p>
            </div>
          </div>

          <div class="bg-cream border border-mist rounded-lg p-4 grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
            <p><span class="text-ink/40">Name:</span> <span class="font-semibold text-ink">{{ internalTrainer.firstName }} {{ internalTrainer.lastName }}</span></p>
            <p><span class="text-ink/40">Email:</span> <span class="font-semibold text-ink">{{ internalTrainer.email }}</span></p>
            <p><span class="text-ink/40">Phone:</span> <span class="font-semibold text-ink">{{ internalTrainer.phone || '—' }}</span></p>
            <p><span class="text-ink/40">Country:</span> <span class="font-semibold text-ink">{{ countryName }}</span></p>
          </div>

          <div>
            <label class="block text-xs font-semibold text-primary-dark mb-1">Core specialty domain <span class="text-coral">*</span></label>
            <input v-model="form.specialty" required type="text" placeholder="e.g. Salesforce Marketing Cloud, Java Microservices" class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
            <p v-if="fieldErrors.specialty" class="text-[11px] text-coral mt-1">{{ fieldErrors.specialty }}</p>
          </div>
        </div>

        <!-- Profil du formateur externe (création et modification) -->
        <div v-else class="bg-white px-6 pt-4 pb-6 sm:px-8 sm:pt-5 sm:pb-8 rounded-lg border border-mist shadow-xs space-y-6">
          <div>
            <h2 class="text-sm font-semibold text-primary-dark">
              Profile Information (External Partner)
            </h2>
            <p v-if="isEditMode" class="text-xs text-ink/50 mt-1">Contact details and specialty</p>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">First name <span class="text-coral">*</span></label>
              <input v-model="form.firstName" required type="text" placeholder="e.g. John" class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
              <p v-if="fieldErrors.firstName" class="text-[11px] text-coral mt-1">{{ fieldErrors.firstName }}</p>
            </div>
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Last name <span class="text-coral">*</span></label>
              <input v-model="form.lastName" required type="text" placeholder="e.g. Smith" class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
              <p v-if="fieldErrors.lastName" class="text-[11px] text-coral mt-1">{{ fieldErrors.lastName }}</p>
            </div>
          </div>

          <!-- Pays et téléphone côte à côte -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <!-- Pays : venant de la base -->
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Country <span class="text-coral">*</span></label>
              <select v-model="form.countryId" required class="w-full border border-mist rounded-md p-3 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none">
                <option v-for="c in countries" :key="c.id" :value="c.id">{{ c.name }} ({{ c.phoneCode }})</option>
              </select>
              <p v-if="fieldErrors.countryId" class="text-[11px] text-coral mt-1">{{ fieldErrors.countryId }}</p>
            </div>

            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Phone</label>
              <div class="flex gap-2">
                <span class="inline-flex items-center px-3.5 rounded-lg border border-mist bg-cream text-xs font-bold text-primary-dark min-w-[70px] justify-center">
                  {{ currentPhoneCode }}
                </span>
                <input v-model="form.phoneNumber" type="tel" placeholder="e.g. 34 12 345 67" class="flex-1 border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
              </div>
            </div>
          </div>

          <!-- Email seul -->
          <div>
            <label class="block text-xs font-semibold text-primary-dark mb-1">Email <span class="text-coral">*</span></label>
            <input v-model="form.email" required type="email" placeholder="e.g. j.smith@external-firm.com" class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
            <p v-if="fieldErrors.email" class="text-[11px] text-coral mt-1">{{ fieldErrors.email }}</p>
          </div>

          <!-- Entreprise et spécialité côte à côte -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <!-- Entreprise : entreprises actives venant de la base -->
            <div class="space-y-1">
              <div class="flex items-center justify-between">
                <label class="block text-xs font-semibold text-primary-dark">Company <span class="text-coral">*</span></label>
                <RouterLink to="/companies/new" class="text-xs font-bold text-primary hover:underline">
                  + Add company
                </RouterLink>
              </div>
              <select v-model="form.companyId" required class="w-full border border-mist rounded-md p-3 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none">
                <option :value="null">-- Select company from directory --</option>
                <option v-for="comp in companyOptions" :key="comp.id" :value="comp.id">
                  {{ comp.name }} ({{ comp.countryName }}){{ comp.active ? '' : ' - inactive' }}
                </option>
              </select>
              <p v-if="fieldErrors.companyId" class="text-[11px] text-coral mt-1">{{ fieldErrors.companyId }}</p>
            </div>

            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Core specialty domain <span class="text-coral">*</span></label>
              <input v-model="form.specialty" required type="text" placeholder="e.g. Salesforce Marketing Cloud, Java Microservices" class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
              <p v-if="fieldErrors.specialty" class="text-[11px] text-coral mt-1">{{ fieldErrors.specialty }}</p>
            </div>
          </div>
        </div>

        <!-- Actions -->
        <div class="flex items-center justify-end gap-3 pt-2">
          <RouterLink to="/trainers" class="px-6 py-3 text-xs font-semibold text-ink/60 hover:bg-cream rounded-lg transition-colors cursor-pointer">
            Cancel
          </RouterLink>
          <button
            type="submit"
            :disabled="saving"
            class="bg-primary hover:bg-primary-dark text-white px-8 py-3 rounded-lg text-xs font-bold shadow-sm transition-colors cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
          >
            {{ saving ? 'Saving...' : 'Save' }}
          </button>
        </div>

      </form>
    </main>
  </MainLayout>
</template>