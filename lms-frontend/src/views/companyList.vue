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
              Partner Companies
            </h1>
            <p class="hidden sm:block text-xs font-normal text-[#252A29]/60">
              Manage external companies affiliated with your training providers
            </p>
          </div>
        </div>

        <button
          @click="openCreateModal"
          class="bg-[#16756F] hover:bg-[#073F3B] text-white px-4 py-2.5 rounded-lg text-xs font-semibold shadow-xs flex items-center gap-2 transition-all cursor-pointer"
        >
          <svg class="w-4 h-4 stroke-[2]" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
          <span class="hidden sm:inline">Add Company</span>
        </button>
      </header>

      <!-- Main Body -->
      <main class="p-6 sm:p-10 space-y-8 max-w-7xl w-full mx-auto">

        <!-- KPI Cards -->
        <div class="grid grid-cols-1 sm:grid-cols-2 gap-5">
          <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
            <div>
              <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">
                {{ selectedStatus === 'ALL' ? 'Total Companies (All)' : 'Total Companies (Active)' }}
              </p>
              <p class="text-2xl font-extrabold text-[#073F3B] mt-1">{{ topTotalCount }}</p>
            </div>
            <div class="w-10 h-10 rounded-xl bg-[#073F3B]/10 text-[#073F3B] flex items-center justify-center font-bold text-xs">🏢</div>
          </div>

          <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
            <div>
              <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Countries Represented</p>
              <p class="text-2xl font-extrabold text-[#16756F] mt-1">{{ availableCountries.length }}</p>
            </div>
            <div class="w-10 h-10 rounded-xl bg-[#16756F]/10 text-[#16756F] flex items-center justify-center font-bold text-xs">🌍</div>
          </div>
        </div>

        <!-- Filter & Search Toolbar -->
        <div class="bg-white p-4 rounded-xl shadow-xs border border-[#E7ECE8] flex flex-col md:flex-row gap-3 items-stretch md:items-center justify-between">
          <div class="flex flex-col sm:flex-row gap-3 items-stretch sm:items-center flex-1">

            <div class="relative flex-1">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3.5 pointer-events-none text-[#252A29]/40">
                <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"/></svg>
              </span>
              <input
                v-model="searchQuery"
                type="text"
                placeholder="Search by company name or email..."
                class="w-full pl-10 pr-4 py-2 border border-[#E7ECE8] rounded-lg text-xs text-[#252A29] focus:outline-none focus:ring-2 focus:ring-[#16756F] focus:border-transparent transition-all placeholder:text-[#252A29]/40"
              />
            </div>

            <!-- Filtre pays dynamique : généré depuis les données, pas de liste figée -->
            <select v-model="selectedCountry" class="border border-[#E7ECE8] rounded-lg px-3 py-2 text-xs text-[#252A29] bg-white focus:outline-none focus:ring-2 focus:ring-[#16756F] cursor-pointer">
              <option value="ALL">All Countries</option>
              <option v-for="country in availableCountries" :key="country" :value="country">{{ country }}</option>
            </select>

            <select v-model="selectedStatus" class="border border-[#E7ECE8] rounded-lg px-3 py-2 text-xs text-[#252A29] bg-white focus:outline-none focus:ring-2 focus:ring-[#16756F] cursor-pointer font-semibold">
              <option value="ALL">All Statuses</option>
              <option value="ACTIVE">Active Only</option>
              <option value="INACTIVE">Inactive Only</option>
            </select>

            <button
              v-if="searchQuery || selectedCountry !== 'ALL' || selectedStatus !== 'ACTIVE'"
              @click="resetFilters"
              class="text-xs font-semibold text-[#D9684A] hover:underline px-2 py-1 cursor-pointer"
            >
              Reset
            </button>
          </div>
        </div>

        <!-- Data Table -->
        <div class="bg-white rounded-xl shadow-xs border border-[#E7ECE8] overflow-hidden">
          <div class="overflow-x-auto">
            <table class="w-full text-left border-collapse min-w-[750px]">
              <thead class="bg-[#F8F6F0] border-b border-[#E7ECE8] text-xs font-bold text-[#073F3B] uppercase tracking-wider">
                <tr>
                  <th class="py-4 px-6">Company</th>
                  <th class="py-4 px-6">Country</th>
                  <th class="py-4 px-6">Contact Email</th>
                  <th class="py-4 px-6">Phone</th>
                  <th class="py-4 px-6 text-right">Actions</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-[#E7ECE8]/60 text-sm">
                <tr v-for="company in filteredCompanies" :key="company.id" class="hover:bg-[#F8F6F0]/50 transition-colors group">
                  <td class="py-4 px-6">
                    <div class="flex items-center gap-3.5">
                      <div class="w-9 h-9 rounded-full bg-[#073F3B]/10 text-[#073F3B] font-bold flex items-center justify-center text-xs flex-shrink-0">
                        {{ company.name.charAt(0) }}
                      </div>
                      <div class="min-w-0">
                        <p class="font-semibold text-[#073F3B] truncate">{{ company.name }}</p>
                        <p v-if="company.address" class="text-xs text-[#252A29]/50 truncate">{{ company.address }}</p>
                      </div>
                    </div>
                  </td>

                  <td class="py-4 px-6">
                    <span class="inline-flex items-center gap-1.5 bg-[#F8F6F0] text-[#073F3B] border border-[#E7ECE8] px-2.5 py-1 rounded-md text-xs font-semibold">
                      {{ countryFlag(company.country) }} {{ company.country }}
                    </span>
                  </td>

                  <td class="py-4 px-6 text-xs text-[#252A29]/70">{{ company.email }}</td>

                  <td class="py-4 px-6 text-xs text-[#252A29]/70">{{ company.phone }}</td>

                  <td class="py-4 px-6 text-right space-x-3">
                    <button @click="openEditModal(company)" class="text-[#16756F] font-semibold text-xs hover:underline cursor-pointer">
                      Edit
                    </button>
                    <button @click="toggleStatus(company)" class="text-[#252A29]/40 hover:text-[#252A29] text-xs font-semibold transition-colors cursor-pointer">
                      {{ company.isActive ? 'Disable' : 'Enable' }}
                    </button>
                    <button @click="deleteCompany(company)" class="text-[#D9684A]/70 hover:text-[#D9684A] text-xs font-semibold transition-colors cursor-pointer">
                      Delete
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div v-if="filteredCompanies.length === 0" class="p-12 text-center text-[#252A29]/40 text-sm">
            No company matches your filtering criteria.
          </div>
        </div>

      </main>
    </div>

    <!-- Modale Ajout / Édition -->
    <div v-if="isModalOpen" class="fixed inset-0 bg-[#071F20]/60 backdrop-blur-xs z-50 flex items-center justify-center p-4 overflow-y-auto">
      <div class="bg-white rounded-xl shadow-xl w-full max-w-lg overflow-hidden border border-[#E7ECE8] my-8">
        <div class="bg-[#073F3B] px-6 py-4 text-white flex justify-between items-center sticky top-0 z-10">
          <h3 class="font-bold text-sm tracking-wide">{{ isEditMode ? 'Edit Company' : 'Add New Company' }}</h3>
          <button @click="isModalOpen = false" class="text-white/60 hover:text-white transition-colors cursor-pointer">&times;</button>
        </div>

        <form @submit.prevent="saveCompany" class="p-6 space-y-4">
          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Company Name *</label>
            <input v-model="form.name" required type="text" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Contact Email *</label>
            <input v-model="form.email" required type="email" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Country *</label>
            <select v-model="form.country" required class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
              <option v-for="country in countrySuggestions" :key="country" :value="country">{{ country }}</option>
            </select>
          </div>

          <!-- Champs fiscaux dynamiques, juste en dessous de Country -->
          <div>
            <div v-if="isMadagascar" class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-[10px] font-bold text-[#252A29]/60 uppercase mb-1">NIF</label>
                <input v-model="form.nif" type="text" placeholder="Numéro d'Identification Fiscale" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
              <div>
                <label class="block text-[10px] font-bold text-[#252A29]/60 uppercase mb-1">STAT</label>
                <input v-model="form.stat" type="text" placeholder="Numéro statistique" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
            </div>

            <div v-else-if="isMauritius" class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-[10px] font-bold text-[#252A29]/60 uppercase mb-1">BRN</label>
                <input v-model="form.brn" type="text" placeholder="Business Registration Number" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
              <div>
                <label class="block text-[10px] font-bold text-[#252A29]/60 uppercase mb-1">TAN</label>
                <input v-model="form.tan" type="text" placeholder="Tax Account Number" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
            </div>

            <div v-else>
              <label class="block text-[10px] font-bold text-[#252A29]/60 uppercase mb-1">Registration / Tax ID</label>
              <input v-model="form.taxId" type="text" placeholder="Local registration or tax number (optional)" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Phone</label>
            <div class="flex gap-1.5">
              <span class="inline-flex items-center px-2 rounded-lg border border-[#E7ECE8] bg-[#F8F6F0] text-xs font-bold text-[#252A29]">
                {{ currentPhoneCode }}
              </span>
              <input v-model="form.phoneNumber" type="tel" placeholder="e.g. 5712 3456" class="flex-1 border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Address</label>
            <input v-model="form.address" type="text" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Company Brief</label>
            <textarea v-model="form.brief" rows="3" placeholder="Short free-text description of the company's activity..."
              class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none resize-none"/>
          </div>

          <div class="pt-3 flex justify-end gap-2 border-t border-[#E7ECE8]">
            <button type="button" @click="isModalOpen = false" class="px-4 py-2 text-xs font-semibold text-[#252A29]/60 hover:bg-[#F8F6F0] rounded-lg cursor-pointer">Cancel</button>
            <button type="submit" class="px-4 py-2 text-xs font-semibold text-white bg-[#16756F] hover:bg-[#073F3B] rounded-lg shadow-xs cursor-pointer">
              {{ isEditMode ? 'Update Company' : 'Create Company' }}
            </button>
          </div>
        </form>
      </div>
    </div>

  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import Sidebar from '../components/Sidebar.vue'

const props = defineProps({
  companies: {
    type: Array,
    required: true
  },
  currentView: {
    type: String,
    default: 'company-list'
  }
})

const emit = defineEmits(['navigate', 'save-company', 'delete-company'])

const isCollapsed = ref(false)
const isMobileMenuOpen = ref(false)

// Suggestions pour le champ pays (juste des suggestions, la liste n'est jamais figée/bloquante)
const countrySuggestions = ['Mauritius', 'Madagascar', 'France', 'Kenya', 'South Africa', 'Réunion', 'India', 'United Arab Emirates']

// Petite table de correspondance pour l'icône drapeau, purement cosmétique — n'importe quel pays reste utilisable même sans entrée ici
const flagMap = {
  mauritius: '🇲🇺',
  madagascar: '🇲🇬',
  france: '🇫🇷',
  kenya: '🇰🇪',
  'south africa': '🇿🇦',
  réunion: '🇷🇪',
  reunion: '🇷🇪',
  india: '🇮🇳',
  'united arab emirates': '🇦🇪'
}

const normalize = (str) => (str || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().trim()

const countryFlag = (country) => flagMap[normalize(country)] || '🌍'

// Indicatif téléphonique automatique selon le pays sélectionné (même logique que le formulaire formateur)
const phoneCodeMap = {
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

const phoneCodeFor = (country) => phoneCodeMap[normalize(country)] || ''

// Filtres
const searchQuery = ref('')
const selectedCountry = ref('ALL')
const selectedStatus = ref('ACTIVE')

// Liste des pays générée dynamiquement depuis les données existantes — jamais figée en dur
const availableCountries = computed(() => {
  const set = new Set(props.companies.map(c => c.country).filter(Boolean))
  return Array.from(set).sort()
})

// Total du KPI : total des actives par défaut, total de tout quand "All" est sélectionné
const topTotalCount = computed(() => {
  if (selectedStatus.value === 'ALL') return props.companies.length
  const wantActive = selectedStatus.value === 'ACTIVE'
  return props.companies.filter(c => c.isActive === wantActive).length
})

const isModalOpen = ref(false)
const isEditMode = ref(false)

const emptyForm = () => ({
  id: null,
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
  taxId: '',
  isActive: true
})

const form = ref(emptyForm())

const isMadagascar = computed(() => normalize(form.value.country).includes('madagascar'))
const isMauritius = computed(() => ['mauritius', 'maurice'].some(k => normalize(form.value.country).includes(k)))
const currentPhoneCode = computed(() => phoneCodeFor(form.value.country))

const filteredCompanies = computed(() => {
  return props.companies.filter(c => {
    const query = searchQuery.value.toLowerCase().trim()
    const matchesSearch = !query ||
      c.name.toLowerCase().includes(query) ||
      c.email.toLowerCase().includes(query)

    const matchesCountry = selectedCountry.value === 'ALL' || c.country === selectedCountry.value

    const matchesStatus = selectedStatus.value === 'ALL' ||
      (selectedStatus.value === 'ACTIVE' && c.isActive) ||
      (selectedStatus.value === 'INACTIVE' && !c.isActive)

    return matchesSearch && matchesCountry && matchesStatus
  })
})

const resetFilters = () => {
  searchQuery.value = ''
  selectedCountry.value = 'ALL'
  selectedStatus.value = 'ACTIVE'
}

const openCreateModal = () => {
  form.value = emptyForm()
  isEditMode.value = false
  isModalOpen.value = true
}

const openEditModal = (company) => {
  const code = phoneCodeFor(company.country)
  const phoneNumber = code && company.phone && company.phone.startsWith(code)
    ? company.phone.slice(code.length).trim()
    : (company.phone || '')

  form.value = { ...emptyForm(), ...company, phoneNumber }
  isEditMode.value = true
  isModalOpen.value = true
}

const saveCompany = () => {
  const { phoneNumber, ...rest } = form.value
  const phone = [currentPhoneCode.value, phoneNumber].filter(Boolean).join(' ')

  if (isEditMode.value) {
    emit('save-company', { ...rest, phone })
  } else {
    emit('save-company', { ...rest, phone, id: Date.now(), isActive: true })
  }
  isModalOpen.value = false
}

const toggleStatus = (company) => {
  emit('save-company', { ...company, isActive: !company.isActive })
}

const deleteCompany = (company) => {
  if (confirm(`Delete "${company.name}"? This cannot be undone.`)) {
    emit('delete-company', company.id)
  }
}
</script>