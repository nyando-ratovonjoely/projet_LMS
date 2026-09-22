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
              Register New Instructor
            </h1>
            <p class="hidden sm:block text-xs font-normal text-[#252A29]/60">
              Add internal employee faculty or onboard external consultant experts
            </p>
          </div>
        </div>

        <button 
          @click="$emit('navigate-back')" 
          class="text-[#252A29]/70 hover:text-[#073F3B] px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-[#E7ECE8] hover:bg-[#F8F6F0] transition-all cursor-pointer"
        >
          <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
          Back to Directory
        </button>
      </header>

      <!-- Form Content -->
      <main class="p-6 sm:p-10 max-w-4xl w-full mx-auto space-y-6">

        <form @submit.prevent="handleSubmit" class="space-y-6">
          
          <!-- STEP 1 -->
          <div class="bg-white p-6 sm:p-8 rounded-xl border border-[#E7ECE8] shadow-xs space-y-4">
            <div>
              <h2 class="text-sm font-bold text-[#073F3B] uppercase tracking-wider">1. Select Classification</h2>
              <p class="text-xs text-[#252A29]/50 mt-1">Choose instructor affiliation to configure system attributes</p>
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2">
              <!-- Internal Option -->
              <label 
                :class="[
                  form.trainerTypeCode === 'INTERNAL' 
                    ? 'border-[#16756F] bg-[#16756F]/5 ring-2 ring-[#16756F]/20' 
                    : 'border-[#E7ECE8] hover:border-gray-300 bg-white'
                ]"
                class="relative border rounded-xl p-5 flex items-start gap-4 cursor-pointer transition-all"
              >
                <input 
                  type="radio" 
                  name="trainerType" 
                  value="INTERNAL" 
                  v-model="form.trainerTypeCode"
                  class="mt-1 text-[#16756F] focus:ring-[#16756F]"
                />
                <div>
                  <div class="flex items-center gap-2">
                    <span class="font-bold text-sm text-[#073F3B]">Internal Staff</span>
                    <span class="bg-[#16756F]/10 text-[#16756F] px-2 py-0.5 rounded text-[10px] font-bold">Spoon Employee</span>
                  </div>
                  <p class="text-xs text-[#252A29]/60 mt-1 leading-relaxed">
                    Select an active internal Spoon Consulting employee from company directory.
                  </p>
                </div>
              </label>

              <!-- External Option -->
              <label 
                :class="[
                  form.trainerTypeCode === 'EXTERNAL' 
                    ? 'border-[#D6A33A] bg-[#D6A33A]/5 ring-2 ring-[#D6A33A]/20' 
                    : 'border-[#E7ECE8] hover:border-gray-300 bg-white'
                ]"
                class="relative border rounded-xl p-5 flex items-start gap-4 cursor-pointer transition-all"
              >
                <input 
                  type="radio" 
                  name="trainerType" 
                  value="EXTERNAL" 
                  v-model="form.trainerTypeCode"
                  class="mt-1 text-[#D6A33A] focus:ring-[#D6A33A]"
                />
                <div>
                  <div class="flex items-center gap-2">
                    <span class="font-bold text-sm text-[#073F3B]">External Vendor</span>
                    <span class="bg-[#D6A33A]/20 text-[#9E731C] px-2 py-0.5 rounded text-[10px] font-bold">Consultant</span>
                  </div>
                  <p class="text-xs text-[#252A29]/60 mt-1 leading-relaxed">
                    Onboard a third-party instructor, freelance expert or partner provider.
                  </p>
                </div>
              </label>
            </div>
          </div>

          <!-- STEP 2 -->
          <div class="bg-white p-6 sm:p-8 rounded-xl border border-[#E7ECE8] shadow-xs space-y-6">
            <div>
              <h2 class="text-sm font-bold text-[#073F3B] uppercase tracking-wider">
                2. Profile Information ({{ form.trainerTypeCode === 'INTERNAL' ? 'Internal Employee' : 'External Partner' }})
              </h2>
              <p class="text-xs text-[#252A29]/50 mt-1">Provide instructor contact and professional expertise details</p>
            </div>

            <!-- Interne -->
            <div v-if="form.trainerTypeCode === 'INTERNAL'" class="space-y-4">
              <div>
                <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">
                  Select Employee (Auto-complete) *
                </label>
                <select 
                  v-model="selectedEmployeeId" 
                  @change="handleEmployeeSelect"
                  required 
                  class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none"
                >
                  <option :value="null">-- Choose Employee from Spoon Directory --</option>
                  <option v-for="emp in internalEmployeeDirectory" :key="emp.id" :value="emp.id">
                    {{ emp.firstName }} {{ emp.lastName }} ({{ emp.email }})
                  </option>
                </select>
              </div>

              <div class="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2">
                <div>
                  <label class="block text-xs font-bold text-[#252A29]/40 uppercase tracking-wider mb-1">First Name</label>
                  <input :value="form.firstName" disabled readonly class="w-full border border-[#E7ECE8] bg-[#F8F6F0] rounded-lg p-3 text-xs text-[#252A29]/60 cursor-not-allowed"/>
                </div>
                <div>
                  <label class="block text-xs font-bold text-[#252A29]/40 uppercase tracking-wider mb-1">Last Name</label>
                  <input :value="form.lastName" disabled readonly class="w-full border border-[#E7ECE8] bg-[#F8F6F0] rounded-lg p-3 text-xs text-[#252A29]/60 cursor-not-allowed"/>
                </div>
              </div>
            </div>

            <!-- Externe -->
            <div v-else class="space-y-6">
              
              <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">First Name *</label>
                  <input v-model="form.firstName" required type="text" placeholder="e.g. Jean-Paul" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
                </div>
                <div>
                  <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Last Name *</label>
                  <input v-model="form.lastName" required type="text" placeholder="e.g. Dupont" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
                </div>
              </div>

              <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Instructor Location / Country *</label>
                  <select 
                    v-model="form.countryCode" 
                    required 
                    class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none"
                  >
                    <option v-for="c in countryReferenceList" :key="c.code" :value="c.code">
                      {{ c.name }} ({{ c.phoneCode }})
                    </option>
                  </select>
                </div>

                <div>
                  <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Instructor Personal Email *</label>
                  <input v-model="form.email" required type="email" placeholder="e.g. jp.dupont@external-firm.com" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
                </div>
              </div>

              <div>
                <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">
                  Instructor Direct Phone Number
                </label>
                <div class="flex gap-2">
                  <span class="inline-flex items-center px-3.5 rounded-lg border border-[#E7ECE8] bg-[#F8F6F0] text-xs font-bold text-[#073F3B] min-w-[70px] justify-center">
                    {{ selectedTrainerPhoneCode }}
                  </span>
                  <input 
                    v-model="form.phoneNumber" 
                    type="tel" 
                    placeholder="e.g. 34 12 345 67" 
                    class="flex-1 border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"
                  />
                </div>
              </div>

              <!-- Liaison Entreprise -->
              <div class="pt-4 border-t border-[#E7ECE8] space-y-4">
                <div class="flex items-center justify-between">
                  <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider">
                    Affiliated Company *
                  </label>
                  <button 
                    type="button" 
                    @click="toggleCompanyMode"
                    class="text-xs font-bold text-[#16756F] hover:underline cursor-pointer"
                  >
                    {{ isCreatingNewCompany ? '← Select Existing Company' : '+ Register New Company' }}
                  </button>
                </div>

                <div v-if="!isCreatingNewCompany">
                  <select 
                    v-model="selectedCompanyId" 
                    @change="handleCompanySelect"
                    required 
                    class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none"
                  >
                    <option :value="null">-- Select Company from Directory --</option>
                    <option v-for="comp in existingCompanies" :key="comp.id" :value="comp.id">
                      {{ comp.name }} (Company in {{ comp.countryCode === 'MU' ? 'Mauritius' : 'Madagascar' }})
                    </option>
                  </select>
                </div>

                <!-- Résumé de la nouvelle entreprise (la saisie complète se fait dans la popup, identique à CompanyList) -->
                <div v-else class="space-y-3 bg-[#F8F6F0]/80 p-5 rounded-xl border border-[#E7ECE8]">
                  <div class="flex items-center justify-between">
                    <p class="text-xs font-bold text-[#073F3B] uppercase tracking-wider">New Company Details</p>
                    <button 
                      type="button" 
                      @click="isCompanyModalOpen = true"
                      class="text-xs font-bold text-[#16756F] hover:underline cursor-pointer"
                    >
                      {{ companyForm.name ? 'Edit Details' : 'Open Form' }}
                    </button>
                  </div>

                  <div v-if="companyForm.name" class="text-xs text-[#252A29]/70 space-y-0.5">
                    <p class="font-semibold text-[#073F3B]">{{ companyForm.name }}</p>
                    <p>{{ companyForm.country }} · {{ companyForm.email || 'No email yet' }}</p>
                  </div>
                  <p v-else class="text-xs text-[#252A29]/40 italic">No company details filled in yet.</p>
                </div>
              </div>

            </div>

            <div>
              <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Core Specialty Domain *</label>
              <input v-model="form.specialty" required type="text" placeholder="e.g. Salesforce Marketing Cloud, Java Microservices" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>

          </div>

          <!-- Actions -->
          <div class="flex items-center justify-end gap-3 pt-2">
            <button 
              type="button" 
              @click="$emit('navigate-back')" 
              class="px-6 py-3 text-xs font-semibold text-[#252A29]/60 hover:bg-[#F8F6F0] rounded-lg transition-colors cursor-pointer"
            >
              Cancel
            </button>
            <button 
              type="submit" 
              class="bg-[#16756F] hover:bg-[#073F3B] text-white px-8 py-3 rounded-lg text-xs font-bold shadow-sm transition-all cursor-pointer"
            >
              Save & Register Trainer
            </button>
          </div>

        </form>

      </main>
    </div>

    <!-- Popup Ajout Entreprise : identique à la modale "Add New Company" de CompanyList.vue -->
    <div v-if="isCompanyModalOpen" class="fixed inset-0 bg-[#071F20]/60 backdrop-blur-xs z-50 flex items-center justify-center p-4 overflow-y-auto">
      <div class="bg-white rounded-xl shadow-xl w-full max-w-lg overflow-hidden border border-[#E7ECE8] my-8">
        <div class="bg-[#073F3B] px-6 py-4 text-white flex justify-between items-center sticky top-0 z-10">
          <h3 class="font-bold text-sm tracking-wide">Add New Company</h3>
          <button @click="isCompanyModalOpen = false" class="text-white/60 hover:text-white transition-colors cursor-pointer">&times;</button>
        </div>

        <div class="p-6 space-y-4">
          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Company Name *</label>
            <input v-model="companyForm.name" required type="text" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Contact Email *</label>
            <input v-model="companyForm.email" required type="email" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Country *</label>
            <select v-model="companyForm.country" required class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
              <option v-for="country in companyCountrySuggestions" :key="country" :value="country">{{ country }}</option>
            </select>
          </div>

          <!-- Champs fiscaux dynamiques, juste en dessous de Country -->
          <div>
            <div v-if="isCompanyMadagascar" class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-[10px] font-bold text-[#252A29]/60 uppercase mb-1">NIF</label>
                <input v-model="companyForm.nif" type="text" placeholder="Numéro d'Identification Fiscale" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
              <div>
                <label class="block text-[10px] font-bold text-[#252A29]/60 uppercase mb-1">STAT</label>
                <input v-model="companyForm.stat" type="text" placeholder="Numéro statistique" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
            </div>

            <div v-else-if="isCompanyMauritius" class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-[10px] font-bold text-[#252A29]/60 uppercase mb-1">BRN</label>
                <input v-model="companyForm.brn" type="text" placeholder="Business Registration Number" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
              <div>
                <label class="block text-[10px] font-bold text-[#252A29]/60 uppercase mb-1">TAN</label>
                <input v-model="companyForm.tan" type="text" placeholder="Tax Account Number" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
            </div>

            <div v-else>
              <label class="block text-[10px] font-bold text-[#252A29]/60 uppercase mb-1">Registration / Tax ID</label>
              <input v-model="companyForm.taxId" type="text" placeholder="Local registration or tax number (optional)" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Phone</label>
            <div class="flex gap-1.5">
              <span class="inline-flex items-center px-2 rounded-lg border border-[#E7ECE8] bg-[#F8F6F0] text-xs font-bold text-[#252A29]">
                {{ companyPhoneCode }}
              </span>
              <input v-model="companyForm.phoneNumber" type="tel" placeholder="e.g. 5712 3456" class="flex-1 border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Address</label>
            <input v-model="companyForm.address" type="text" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Company Brief</label>
            <textarea v-model="companyForm.brief" rows="3" placeholder="Short free-text description of the company's activity..."
              class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none resize-none"/>
          </div>

          <div class="pt-3 flex justify-end gap-2 border-t border-[#E7ECE8]">
            <button type="button" @click="isCompanyModalOpen = false" class="px-4 py-2 text-xs font-semibold text-[#252A29]/60 hover:bg-[#F8F6F0] rounded-lg cursor-pointer">Cancel</button>
            <button type="button" @click="isCompanyModalOpen = false" class="px-4 py-2 text-xs font-semibold text-white bg-[#16756F] hover:bg-[#073F3B] rounded-lg shadow-xs cursor-pointer">
              Save Company Details
            </button>
          </div>
        </div>
      </div>
    </div>

  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import Sidebar from '../components/Sidebar.vue'

defineProps({
  currentView: {
    type: String,
    default: 'add-trainer'
  }
})

const emit = defineEmits(['navigate-back', 'navigate', 'add-trainer'])

const isCollapsed = ref(false)
const isMobileMenuOpen = ref(false)

// Table de référence des pays (formateur)
const countryReferenceList = ref([
  { id: 1, code: 'MU', name: 'Mauritius', phoneCode: '+230' },
  { id: 2, code: 'MG', name: 'Madagascar', phoneCode: '+261' }
])

const selectedEmployeeId = ref(null)
const internalEmployeeDirectory = ref([
  { id: 101, firstName: 'Celine', lastName: 'Aubert', email: 'celine.aubert@spoonconsulting.com' },
  { id: 102, firstName: 'Kevin', lastName: 'Bacha', email: 'kevin.bacha@spoonconsulting.com' },
  { id: 103, firstName: 'Rajesh', lastName: 'Kumar', email: 'rajesh.kumar@spoonconsulting.com' }
])

const isCreatingNewCompany = ref(false)
const selectedCompanyId = ref(null)
const selectedCompany = ref(null)

const existingCompanies = ref([
  { id: 1, name: 'Tech Advisory Ltd', email: 'contact@techadvisory.mu', phoneNumber: '5123 4567', countryCode: 'MU', phoneCode: '+230', taxIdentifier1: '20345678', taxIdentifier2: 'C07012345' },
  { id: 2, name: 'Data Insights Corp', email: 'info@datainsights.mg', phoneNumber: '34 12 345 67', countryCode: 'MG', phoneCode: '+261', taxIdentifier1: '3000123456', taxIdentifier2: '62011 11 2021 0 10123' }
])

// --- Popup "Add New Company" : même structure de données que CompanyList.vue ---
const isCompanyModalOpen = ref(false)

const companyCountrySuggestions = ['Mauritius', 'Madagascar', 'France', 'Kenya', 'South Africa', 'Réunion', 'India', 'United Arab Emirates']

const companyPhoneCodeMap = {
  mauritius: '+230',
  madagascar: '+261',
  france: '+33',
  kenya: '+254',
  'south africa': '+27',
  réunion: '+262',
  reunion: '+262',
  india: '+91',
  'united arab emirates': '+971'
}

const normalizeCompanyCountry = (str) => (str || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().trim()
const companyPhoneCodeFor = (country) => companyPhoneCodeMap[normalizeCompanyCountry(country)] || ''

const companyForm = ref({
  name: '',
  email: '',
  phoneNumber: '',
  country: 'Mauritius',
  address: '',
  brief: '',
  nif: '',
  stat: '',
  brn: '',
  tan: '',
  taxId: ''
})

const isCompanyMadagascar = computed(() => normalizeCompanyCountry(companyForm.value.country).includes('madagascar'))
const isCompanyMauritius = computed(() => ['mauritius', 'maurice'].some(k => normalizeCompanyCountry(companyForm.value.country).includes(k)))
const companyPhoneCode = computed(() => companyPhoneCodeFor(companyForm.value.country))

const toggleCompanyMode = () => {
  isCreatingNewCompany.value = !isCreatingNewCompany.value
  if (isCreatingNewCompany.value) {
    isCompanyModalOpen.value = true
  }
}
// --- Fin popup "Add New Company" ---

const form = ref({
  trainerTypeCode: 'INTERNAL',
  firstName: '',
  lastName: '',
  email: '',
  phoneNumber: '',
  countryCode: 'MU', // Pays propre au formateur (par defaut MU)
  specialty: ''
})

// Calcul réactif de l'indicatif téléphonique selon form.countryCode
const selectedTrainerPhoneCode = computed(() => {
  const match = countryReferenceList.value.find(c => c.code === form.value.countryCode)
  return match ? match.phoneCode : '+230'
})

const handleEmployeeSelect = () => {
  const emp = internalEmployeeDirectory.value.find(e => e.id === selectedEmployeeId.value)
  if (emp) {
    form.value.firstName = emp.firstName
    form.value.lastName = emp.lastName
    form.value.email = emp.email
    form.value.countryCode = 'MU'
  }
}

const handleCompanySelect = () => {
  selectedCompany.value = existingCompanies.value.find(c => c.id === selectedCompanyId.value) || null
}

const handleSubmit = () => {
  const isExternal = form.value.trainerTypeCode === 'EXTERNAL'
  let companyData = null

  if (isExternal) {
    if (isCreatingNewCompany.value) {
      companyData = {
        id: Date.now(),
        ...companyForm.value
      }
    } else {
      companyData = selectedCompany.value
    }
  }

  const newTrainer = {
    id: Date.now(),
    firstName: form.value.firstName,
    lastName: form.value.lastName,
    email: form.value.email,
    phoneNumber: form.value.phoneNumber,
    phoneCode: selectedTrainerPhoneCode.value,
    countryCode: form.value.countryCode, // Vrai pays du formateur
    companyName: isExternal ? (companyData?.name || 'External Firm') : 'Spoon Consulting',
    companyEmail: isExternal ? companyData?.email : null,
    companyId: isExternal ? companyData?.id : null,
    companyCountryCode: isExternal ? (companyData?.countryCode || 'MU') : 'MU',
    specialty: form.value.specialty,
    trainerTypeId: isExternal ? 2 : 1,
    trainerTypeCode: form.value.trainerTypeCode,
    trainerTypeLabel: isExternal ? 'External Vendor' : 'Internal Staff',
    isActive: true
  }

  emit('add-trainer', newTrainer)
  emit('navigate-back')
}
</script>