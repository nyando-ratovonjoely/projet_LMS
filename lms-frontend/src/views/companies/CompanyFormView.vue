<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import MainLayout from '../../layouts/MainLayout.vue'
import { showToast } from '../../components/Toast.vue'
import { getErrorMessage, getFieldErrors } from '../../services/api'
import { getCompany, createCompany, updateCompany } from '../../services/companyService'
import { getCountries } from '../../services/referenceService'

const route = useRoute()
const router = useRouter()

// Création ou modification ? (il y a un id dans l'adresse en modification)
const isEditMode = computed(() => !!route.params.id)

// ----- Données de la page -----
const countries = ref([])
const form = ref({
  name: '',
  email: '',
  phoneNumber: '',
  countryId: null,
  address: '',
  brief: '',
  taxValues: {}   // valeur de chaque identifiant fiscal, par type : { 1: "3001234567" }
})
const errorMessage = ref('')
const fieldErrors = ref({})
const saving = ref(false)

// Pays choisi → son indicatif et ses identifiants fiscaux
const selectedCountry = computed(() => countries.value.find(c => c.id === form.value.countryId))
const currentPhoneCode = computed(() => selectedCountry.value?.phoneCode || '')
const currentTaxIdTypes = computed(() => selectedCountry.value?.taxIdTypes || [])

// ----- Chargement -----
onMounted(async () => {
  try {
    countries.value = await getCountries()
    if (isEditMode.value) {
      const company = await getCompany(route.params.id)
      fillForm(company)
    } else {
      const mauritius = countries.value.find(c => c.abbreviation === 'MU')
      form.value.countryId = mauritius ? mauritius.id : countries.value[0]?.id
      fillDemoCompany()   // PRÉSENTATION : supprimer cette ligne après la soutenance
    }
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
})

// Remplit le formulaire avec une entreprise existante
const fillForm = (company) => {
  // On retire l'indicatif du téléphone ("+261 34 00 000 00" → "34 00 000 00")
  const country = countries.value.find(c => c.id === company.countryId)
  const code = country ? country.phoneCode : ''
  let phoneNumber = company.phone || ''
  if (code && phoneNumber.startsWith(code)) {
    phoneNumber = phoneNumber.slice(code.length).trim()
  }

  // Identifiants fiscaux : liste → { typeId: valeur }
  const taxValues = {}
  for (const taxId of company.taxIds) {
    taxValues[taxId.taxIdTypeId] = taxId.value
  }

  form.value = {
    name: company.name,
    email: company.email,
    phoneNumber,
    countryId: company.countryId,
    address: company.address || '',
    brief: company.brief || '',
    taxValues
  }
}

// PRÉSENTATION : pré-remplit le formulaire de création avec une entreprise de démonstration.
// Les identifiants fiscaux sont retrouvés par leur code (NIF, STAT) : aucun id écrit en dur.
const fillDemoCompany = () => {
  const madagascar = countries.value.find(c => c.abbreviation === 'MG')
  if (!madagascar) return

  const taxValues = {}
  for (const type of madagascar.taxIdTypes) {
    if (type.code === 'NIF') taxValues[type.id] = '9007890123'
    if (type.code === 'STAT') taxValues[type.id] = '62011112021007890'
  }

  form.value = {
    name: 'Mahajanga Tech Partners SARL',
    email: 'contact@mahajanga-tech.mg',
    phoneNumber: '20 62 245 18',   // l'indicatif +261 est ajouté à l'enregistrement
    countryId: madagascar.id,
    address: 'Rue Flacourt, Mahajanga',
    brief: 'Salesforce automation and CRM training partner in the north-west of Madagascar.',
    taxValues
  }
}

// ----- Enregistrement -----

// Transforme le formulaire en données attendues par l'API
const buildRequest = () => {
  const phone = form.value.phoneNumber
    ? `${currentPhoneCode.value} ${form.value.phoneNumber}`.trim()
    : null

  // Seulement les identifiants du pays choisi, et seulement ceux remplis
  const taxIds = []
  for (const type of currentTaxIdTypes.value) {
    const value = form.value.taxValues[type.id]
    if (value && value.trim() !== '') {
      taxIds.push({ taxIdTypeId: type.id, value: value.trim() })
    }
  }

  return {
    name: form.value.name,
    email: form.value.email,
    phone,
    address: form.value.address || null,
    countryId: form.value.countryId,
    brief: form.value.brief || null,
    taxIds
  }
}

const handleSubmit = async () => {
  errorMessage.value = ''
  fieldErrors.value = {}
  saving.value = true
  try {
    if (isEditMode.value) {
      await updateCompany(route.params.id, buildRequest())
    } else {
      await createCompany(buildRequest())
    }
    showToast('Company saved.')
    router.push('/companies')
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
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 21h18M5 21V7l8-4v18M19 21V11l-6-4m-4 6h.01M9 16h.01M9 12h.01"/></svg>
        </div>
        <div class="space-y-0.5">
          <h1 class="text-xl font-bold tracking-tight text-ink leading-tight">
            {{ isEditMode ? 'Edit company' : 'Add company' }}
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/50">
            {{ isEditMode ? 'Company details' : 'A partner company of external trainers' }}
          </p>
        </div>
      </div>

      <RouterLink
        to="/companies"
        class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-colors cursor-pointer"
      >
        <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
        Back to companies
      </RouterLink>
      </div>
    </header>

    <!-- Form Content -->
    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-6">

      <!-- Message d'erreur -->
      <div v-if="errorMessage" class="sticky top-[calc(4.5rem+1px)] z-[5] bg-white border border-coral/40 border-l-4 border-l-coral text-coral shadow-sm text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>

      <form @submit.prevent="handleSubmit" class="space-y-6">
        <div class="bg-white p-6 sm:p-8 rounded-lg border border-mist shadow-xs space-y-4">
          <!-- Nom et email côte à côte -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Company name <span class="text-coral">*</span></label>
              <input v-model="form.name" required type="text" class="w-full border border-mist rounded-md p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
              <p v-if="fieldErrors.name" class="text-[11px] text-coral mt-1">{{ fieldErrors.name }}</p>
            </div>

            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Contact email <span class="text-coral">*</span></label>
              <input v-model="form.email" required type="email" class="w-full border border-mist rounded-md p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
              <p v-if="fieldErrors.email" class="text-[11px] text-coral mt-1">{{ fieldErrors.email }}</p>
            </div>
          </div>

          <!-- Pays et téléphone côte à côte -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Country <span class="text-coral">*</span></label>
              <select v-model="form.countryId" required class="w-full border border-mist rounded-md p-2.5 text-xs bg-white focus:ring-2 focus:ring-primary focus:outline-none">
                <option v-for="country in countries" :key="country.id" :value="country.id">{{ country.name }}</option>
              </select>
            </div>

            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Phone</label>
              <div class="flex gap-1.5">
                <span class="inline-flex items-center px-2 rounded-lg border border-mist bg-cream text-xs font-bold text-ink">
                  {{ currentPhoneCode }}
                </span>
                <input v-model="form.phoneNumber" type="tel" placeholder="e.g. 5712 3456" class="flex-1 border border-mist rounded-md p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
              </div>
            </div>
          </div>

          <!-- Identifiants fiscaux : générés selon le pays choisi (ex : NIF + STAT pour Madagascar) -->
          <div v-if="currentTaxIdTypes.length > 0" class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div v-for="type in currentTaxIdTypes" :key="type.id">
              <label class="block text-xs font-semibold text-ink/60 mb-1">{{ type.code }}</label>
              <input v-model="form.taxValues[type.id]" type="text" :placeholder="type.label" class="w-full border border-mist rounded-md p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
              <!-- Erreur du backend sur ce champ (ex : identifiant déjà utilisé par une autre entreprise) -->
              <p v-if="fieldErrors['taxId_' + type.id]" class="text-[11px] text-coral mt-1">{{ fieldErrors['taxId_' + type.id] }}</p>
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-primary-dark mb-1">Address</label>
            <input v-model="form.address" type="text" class="w-full border border-mist rounded-md p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
          </div>

          <div>
            <label class="block text-xs font-semibold text-primary-dark mb-1">Company brief</label>
            <textarea v-model="form.brief" rows="3" placeholder="Short free-text description of the company's activity..."
              class="w-full border border-mist rounded-md p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none resize-none"/>
          </div>
        </div>

        <!-- Actions -->
        <div class="flex items-center justify-end gap-3 pt-2">
          <RouterLink
            to="/companies"
            class="px-6 py-3 text-xs font-semibold text-ink/60 hover:bg-cream rounded-lg transition-colors cursor-pointer"
          >
            Cancel
          </RouterLink>
          <button
            type="submit"
            :disabled="saving"
            class="bg-primary hover:bg-primary-dark text-white px-8 py-3 rounded-lg text-xs font-bold shadow-sm transition-colors cursor-pointer disabled:opacity-50"
          >
            {{ saving ? 'Saving...' : 'Save' }}
          </button>
        </div>
      </form>
    </main>
  </MainLayout>
</template>