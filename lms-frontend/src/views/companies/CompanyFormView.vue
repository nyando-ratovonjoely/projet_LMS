<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import MainLayout from '../../layouts/MainLayout.vue'
import { useCompaniesStore } from '../../stores/companies'
import { getErrorMessage, getFieldErrors } from '../../services/api'

const route = useRoute()
const router = useRouter()
const companiesStore = useCompaniesStore()

const isEditMode = computed(() => !!route.params.id)

// Données du formulaire
const form = ref({
  name: '',
  email: '',
  phoneNumber: '',
  countryId: null,
  address: '',
  brief: '',
  taxValues: {}   // valeur de chaque identifiant fiscal, par type : { 1: "3001234567", 2: "..." }
})

const errorMessage = ref('')  // message d'erreur général
const fieldErrors = ref({})   // erreurs par champ, ex : { name: "Le nom est obligatoire" }
const saving = ref(false)     // true pendant l'enregistrement

// Pays sélectionné → son indicatif et ses identifiants fiscaux
const selectedCountry = computed(() =>
  companiesStore.countries.find(c => c.id === form.value.countryId)
)
const currentPhoneCode = computed(() => selectedCountry.value?.phoneCode || '')
const currentTaxIdTypes = computed(() => selectedCountry.value?.taxIdTypes || [])

// Au chargement : pays, puis entreprise (en modification) ou Maurice par défaut (en création)
onMounted(async () => {
  try {
    await companiesStore.loadCountries()
    if (isEditMode.value) {
      const company = await companiesStore.getCompany(route.params.id)
      fillForm(company)
    } else {
      const mauritius = companiesStore.countries.find(c => c.abbreviation === 'MU')
      form.value.countryId = mauritius ? mauritius.id : companiesStore.countries[0]?.id
    }
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
})

// Remplit le formulaire avec une entreprise existante
const fillForm = (company) => {
  // Le téléphone est enregistré avec l'indicatif ("+261 34 00 000 00") : on retire l'indicatif
  const country = companiesStore.countries.find(c => c.id === company.countryId)
  const code = country ? country.phoneCode : ''
  let phoneNumber = company.phone || ''
  if (code && phoneNumber.startsWith(code)) {
    phoneNumber = phoneNumber.slice(code.length).trim()
  }

  // Identifiants fiscaux : liste → objet { typeId: valeur }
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

// Prépare les données au format attendu par l'API (CompanyRequest)
const buildRequest = () => {
  const phone = form.value.phoneNumber
    ? `${currentPhoneCode.value} ${form.value.phoneNumber}`.trim()
    : null

  // On n'envoie que les identifiants du pays choisi, et seulement ceux remplis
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

// Enregistrer : création ou modification
const handleSubmit = async () => {
  errorMessage.value = ''
  fieldErrors.value = {}
  saving.value = true
  try {
    const request = buildRequest()
    if (isEditMode.value) {
      await companiesStore.updateCompany(route.params.id, request)
    } else {
      await companiesStore.createCompany(request)
    }
    router.push('/companies')
  } catch (error) {
    // On reste sur la page et on affiche les erreurs renvoyées par le backend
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
    <header class="h-28 bg-white border-b border-mist px-6 sm:px-12 flex items-center justify-between sticky top-0 z-10 shadow-xs">
      <div class="flex items-center gap-4">
        <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink hover:bg-cream">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>

        <div class="space-y-0.5">
          <h1 class="text-base sm:text-lg font-bold text-primary-dark uppercase tracking-wider leading-tight">
            {{ isEditMode ? 'Edit Company' : 'Register New Company' }}
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/60">
            {{ isEditMode ? 'Update this partner company\'s details' : 'Add a new partner company affiliated with your training providers' }}
          </p>
        </div>
      </div>

      <RouterLink
        to="/companies"
        class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-all cursor-pointer"
      >
        <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
        Back to Companies
      </RouterLink>
    </header>

    <!-- Form Content -->
    <main class="p-6 sm:p-10 max-w-3xl w-full mx-auto space-y-6">

      <!-- Message d'erreur -->
      <div v-if="errorMessage" class="bg-coral/10 border border-coral/30 text-coral text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>

      <form @submit.prevent="handleSubmit" class="space-y-6">
        <div class="bg-white p-6 sm:p-8 rounded-xl border border-mist shadow-xs space-y-4">
          <div>
            <label class="block text-[11px] font-bold text-primary-dark uppercase mb-1">Company Name *</label>
            <input v-model="form.name" required type="text" class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
            <p v-if="fieldErrors.name" class="text-[11px] text-coral mt-1">{{ fieldErrors.name }}</p>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-primary-dark uppercase mb-1">Contact Email *</label>
            <input v-model="form.email" required type="email" class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
            <p v-if="fieldErrors.email" class="text-[11px] text-coral mt-1">{{ fieldErrors.email }}</p>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-primary-dark uppercase mb-1">Country *</label>
            <select v-model="form.countryId" required class="w-full border border-mist rounded-lg p-2.5 text-xs bg-white focus:ring-2 focus:ring-primary focus:outline-none">
              <option v-for="country in companiesStore.countries" :key="country.id" :value="country.id">{{ country.name }}</option>
            </select>
          </div>

          <!-- Identifiants fiscaux : générés selon le pays choisi (ex : NIF + STAT pour Madagascar) -->
          <div v-if="currentTaxIdTypes.length > 0" class="grid grid-cols-2 gap-3">
            <div v-for="type in currentTaxIdTypes" :key="type.id">
              <label class="block text-[10px] font-bold text-ink/60 uppercase mb-1">{{ type.code }}</label>
              <input v-model="form.taxValues[type.id]" type="text" :placeholder="type.label" class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
            </div>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-primary-dark uppercase mb-1">Phone</label>
            <div class="flex gap-1.5">
              <span class="inline-flex items-center px-2 rounded-lg border border-mist bg-cream text-xs font-bold text-ink">
                {{ currentPhoneCode }}
              </span>
              <input v-model="form.phoneNumber" type="tel" placeholder="e.g. 5712 3456" class="flex-1 border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
            </div>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-primary-dark uppercase mb-1">Address</label>
            <input v-model="form.address" type="text" class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-primary-dark uppercase mb-1">Company Brief</label>
            <textarea v-model="form.brief" rows="3" placeholder="Short free-text description of the company's activity..."
              class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none resize-none"/>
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
            class="bg-primary hover:bg-primary-dark text-white px-8 py-3 rounded-lg text-xs font-bold shadow-sm transition-all cursor-pointer disabled:opacity-50"
          >
            {{ saving ? 'Saving...' : (isEditMode ? 'Update Company' : 'Create Company') }}
          </button>
        </div>
      </form>
    </main>
  </MainLayout>
</template>