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
          <button @click="isMobileMenuOpen = true" class="lg:hidden p-2 rounded-lg text-gray-600 hover:bg-[#F8F6F0] focus:outline-none">
            <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
          </button>

          <div class="space-y-0.5">
            <h1 class="text-base sm:text-lg font-bold text-[#073F3B] uppercase tracking-wider leading-tight">
              Trainer Directory
            </h1>
            <p class="hidden sm:block text-xs font-normal text-[#252A29]/60">
              Configure, monitor, and assign internal faculty and external consulting instructors
            </p>
          </div>
        </div>

        <button 
          @click="$emit('open-add-page')" 
          class="bg-[#16756F] hover:bg-[#073F3B] text-white px-4 py-2.5 rounded-lg text-xs font-semibold shadow-xs flex items-center gap-2 transition-all cursor-pointer"
        >
          <svg class="w-4 h-4 stroke-[2]" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
          <span class="hidden sm:inline">Add New Trainer</span>
        </button>
      </header>

      <!-- Main Body -->
      <main class="p-6 sm:p-10 space-y-8 max-w-7xl w-full mx-auto">
        
        <!-- KPI Cards -->
        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
          <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
            <div>
              <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Filtered Total</p>
              <p class="text-2xl font-extrabold text-[#073F3B] mt-1">{{ filteredTrainers.length }}</p>
            </div>
            <div class="w-10 h-10 rounded-xl bg-[#073F3B]/10 text-[#073F3B] flex items-center justify-center font-bold">
              <svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17 20h5v-2a3 3 0 00-5.356-1.857M17 20H7m10 0v-2c0-.656-.126-1.283-.356-1.857M7 20H2v-2a3 3 0 002 2 2 2 0 012 2v2.945M8 3.935V5.5A2.5 2.5 0 0010.5 8h.5a2 2 0 012 2v1a2 2 0 002 2h2.108M19 19.076D"/></svg>
            </div>
          </div>

          <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
            <div>
              <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Internal Staff</p>
              <p class="text-2xl font-extrabold text-[#16756F] mt-1">
                {{ filteredTrainers.filter(t => t.trainerTypeCode === 'INTERNAL').length }}
              </p>
            </div>
            <div class="w-10 h-10 rounded-xl bg-[#16756F]/10 text-[#16756F] flex items-center justify-center font-bold">
              <svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 21V5a2 2 0 00-2-2H7a2 2 0 00-2 2v16m14 0h2m-2 0h-5m-9 0H3m2 0h5m3 0h4m-4-8a3 3 0 11-6 0 3 3 0 016 0z"/></svg>
            </div>
          </div>

          <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
            <div>
              <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">External Vendors</p>
              <p class="text-2xl font-extrabold text-[#D6A33A] mt-1">
                {{ filteredTrainers.filter(t => t.trainerTypeCode === 'EXTERNAL').length }}
              </p>
            </div>
            <div class="w-10 h-10 rounded-xl bg-[#D6A33A]/15 text-[#D6A33A] flex items-center justify-center font-bold">
              <svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 13.255A23.931 23.931 0 0112 15c-3.183 0-6.22-.62-9-1.745M16 6V4a2 2 0 00-2-2h-4a2 2 0 00-2 2v2m4 6h.01M5 20h14a2 2 0 002-2V8a2 2 0 00-2-2H5a2 2 0 00-2 2v10a2 2 0 002 2z"/></svg>
            </div>
          </div>

          <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
            <div>
              <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Jurisdiction</p>
              <p class="text-2xl font-extrabold text-[#D9684A] mt-1">
                {{ selectedCountryCode === 'ALL' ? 'ALL' : selectedCountryCode }}
              </p>
            </div>
            <div class="w-10 h-10 rounded-xl bg-[#D9684A]/10 text-[#D9684A] flex items-center justify-center font-bold text-xs">
              🌍
            </div>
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
                placeholder="Search by name, email, company or specialty..." 
                class="w-full pl-10 pr-4 py-2 border border-[#E7ECE8] rounded-lg text-xs text-[#252A29] focus:outline-none focus:ring-2 focus:ring-[#16756F] focus:border-transparent transition-all placeholder:text-[#252A29]/40"
              />
            </div>

            <select v-model="selectedTypeCode" class="border border-[#E7ECE8] rounded-lg px-3 py-2 text-xs text-[#252A29] bg-white focus:outline-none focus:ring-2 focus:ring-[#16756F] cursor-pointer">
              <option value="ALL">All Trainer Types</option>
              <option value="INTERNAL">Internal Staff</option>
              <option value="EXTERNAL">External Vendor</option>
            </select>

            <select v-model="selectedCountryCode" class="border border-[#E7ECE8] rounded-lg px-3 py-2 text-xs text-[#252A29] bg-white focus:outline-none focus:ring-2 focus:ring-[#16756F] cursor-pointer">
              <option value="ALL">All Countries</option>
              <option value="MU">🇲🇺 Mauritius (MU)</option>
              <option value="MG">🇲🇬 Madagascar (MG)</option>
            </select>

            <select v-model="selectedStatus" class="border border-[#E7ECE8] rounded-lg px-3 py-2 text-xs text-[#252A29] bg-white focus:outline-none focus:ring-2 focus:ring-[#16756F] cursor-pointer font-semibold">
              <option value="ALL">All Statuses</option>
              <option value="ACTIVE">Active Only</option>
              <option value="INACTIVE">Inactive Only</option>
            </select>

            <button 
              v-if="searchQuery || selectedTypeCode !== 'ALL' || selectedCountryCode !== 'ALL' || selectedStatus !== 'ACTIVE'"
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
            <table class="w-full text-left border-collapse min-w-[850px]">
              <thead class="bg-[#F8F6F0] border-b border-[#E7ECE8] text-xs font-bold text-[#073F3B] uppercase tracking-wider">
                <tr>
                  <th class="py-4 px-6">Trainer</th>
                  <th class="py-4 px-6">Type</th>
                  <th class="py-4 px-6">Jurisdiction</th>
                  <th class="py-4 px-6">Affiliated Company</th>
                  <th class="py-4 px-6">Specialty</th>
                  <th class="py-4 px-6">Status</th>
                  <th class="py-4 px-6 text-right">Actions</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-[#E7ECE8]/60 text-sm">
                <tr v-for="trainer in filteredTrainers" :key="trainer.id" class="hover:bg-[#F8F6F0]/50 transition-colors group">
                  <td class="py-4 px-6">
                    <div class="flex items-center gap-3.5">
                      <div class="w-9 h-9 rounded-full bg-[#073F3B]/10 text-[#073F3B] font-bold flex items-center justify-center text-xs flex-shrink-0">
                        {{ trainer.firstName.charAt(0) }}{{ trainer.lastName.charAt(0) }}
                      </div>
                      <div class="min-w-0">
                        <p class="font-semibold text-[#073F3B] truncate">{{ trainer.firstName }} {{ trainer.lastName }}</p>
                        <p class="text-xs text-[#252A29]/50 truncate">{{ trainer.email }}</p>
                        <p v-if="trainer.phoneNumber" class="text-[10px] text-[#252A29]/70 font-medium">
                          📞 {{ trainer.phoneCode || (trainer.countryCode === 'MG' ? '+261' : '+230') }} {{ trainer.phoneNumber }}
                        </p>
                      </div>
                    </div>
                  </td>

                  <td class="py-4 px-6">
                    <span 
                      :class="trainer.trainerTypeCode === 'INTERNAL' 
                        ? 'bg-[#16756F]/10 text-[#16756F] border-[#16756F]/20' 
                        : 'bg-[#D6A33A]/15 text-[#9E731C] border-[#D6A33A]/30'"
                      class="px-2.5 py-1 rounded-full text-[11px] font-bold border inline-block"
                    >
                      {{ trainer.trainerTypeLabel }}
                    </span>
                  </td>

                  <td class="py-4 px-6">
                    <div class="flex items-center gap-2">
                      <span v-if="trainer.countryCode === 'MU' || (!trainer.countryCode && trainer.trainerTypeCode === 'INTERNAL')" class="inline-flex items-center gap-1 bg-[#16756F]/10 text-[#16756F] px-2 py-0.5 rounded text-xs font-bold border border-[#16756F]/20">
                        🇲🇺 MU
                      </span>
                      <span v-else-if="trainer.countryCode === 'MG'" class="inline-flex items-center gap-1 bg-[#D9684A]/10 text-[#D9684A] px-2 py-0.5 rounded text-xs font-bold border border-[#D9684A]/20">
                        🇲🇬 MG
                      </span>
                    </div>
                  </td>

                  <td class="py-4 px-6 font-medium text-[#252A29]">
                    <div v-if="trainer.trainerTypeCode === 'INTERNAL'" class="flex items-center gap-1.5 text-xs text-[#252A29]/60">
                      <span class="w-2 h-2 rounded-full bg-[#16756F]"></span>
                      Spoon Consulting
                    </div>
                    <div v-else>
                      <p class="text-xs font-bold text-[#073F3B]">{{ trainer.companyName || 'External Company' }}</p>
                      <p v-if="trainer.companyEmail" class="text-[10px] text-[#252A29]/50">{{ trainer.companyEmail }}</p>
                    </div>
                  </td>

                  <td class="py-4 px-6">
                    <span class="bg-[#F8F6F0] text-[#073F3B] border border-[#E7ECE8] px-2.5 py-1 rounded-md text-xs font-medium inline-block">
                      {{ trainer.specialty }}
                    </span>
                  </td>

                  <td class="py-4 px-6">
                    <span class="inline-flex items-center gap-2 text-xs font-semibold">
                      <span :class="trainer.isActive ? 'bg-[#16756F]' : 'bg-[#D9684A]'" class="w-2 h-2 rounded-full"></span>
                      <span :class="trainer.isActive ? 'text-[#16756F]' : 'text-[#D9684A]'">
                        {{ trainer.isActive ? 'Active' : 'Inactive' }}
                      </span>
                    </span>
                  </td>

                  <td class="py-4 px-6 text-right space-x-3">
                    <button @click="openAuditModal(trainer)" class="text-[#252A29]/40 hover:text-[#073F3B] p-1 transition-colors cursor-pointer" title="Audit Trail">
                      <svg class="w-4 h-4 inline" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
                    </button>
                    
                    <button 
                      v-if="trainer.trainerTypeCode === 'EXTERNAL'" 
                      @click="openEditModal(trainer)" 
                      class="text-[#16756F] font-semibold hover:underline cursor-pointer"
                    >
                      Edit
                    </button>
                    
                    <button @click="toggleStatus(trainer)" class="text-[#252A29]/40 hover:text-[#252A29] transition-colors cursor-pointer">
                      {{ trainer.isActive ? 'Disable' : 'Enable' }}
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div v-if="filteredTrainers.length === 0" class="p-12 text-center text-[#252A29]/40 text-sm">
            No instructors match your filtering criteria.
          </div>
        </div>

      </main>
    </div>

    <!-- Modale Edit -->
    <div v-if="isEditModalOpen" class="fixed inset-0 bg-[#071F20]/60 backdrop-blur-xs z-50 flex items-center justify-center p-4">
      <div class="bg-white rounded-xl shadow-xl w-full max-w-lg overflow-hidden border border-[#E7ECE8]">
        <div class="bg-[#073F3B] px-6 py-4 text-white flex justify-between items-center">
          <h3 class="font-bold text-sm tracking-wide">Edit External Instructor Profile</h3>
          <button @click="isEditModalOpen = false" class="text-white/60 hover:text-white transition-colors cursor-pointer">&times;</button>
        </div>

        <form @submit.prevent="saveEdit" class="p-6 space-y-4">
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">First Name *</label>
              <input v-model="editForm.firstName" required type="text" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
            <div>
              <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Last Name *</label>
              <input v-model="editForm.lastName" required type="text" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Personal Email *</label>
            <input v-model="editForm.email" required type="email" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Country / Jurisdiction *</label>
              <select v-model="editForm.countryCode" required class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
                <option value="MU">Mauritius (+230)</option>
                <option value="MG">Madagascar (+261)</option>
              </select>
            </div>
            <div>
              <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Direct Phone</label>
              <div class="flex gap-1.5">
                <span class="inline-flex items-center px-2 rounded-lg border border-[#E7ECE8] bg-[#F8F6F0] text-xs font-bold text-[#252A29]">
                  {{ editForm.countryCode === 'MG' ? '+261' : '+230' }}
                </span>
                <input v-model="editForm.phoneNumber" type="tel" placeholder="e.g. 34 12 345 67" class="flex-1 border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
            </div>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Affiliated Company *</label>
            <select v-model="editForm.companyId" @change="handleEditCompanyChange" required class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none font-medium">
              <option v-for="comp in companyListReference" :key="comp.id" :value="comp.id">
                {{ comp.name }} ({{ comp.countryCode === 'MU' ? 'Mauritius' : 'Madagascar' }})
              </option>
            </select>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-[#073F3B] uppercase mb-1">Core Expertise Domain *</label>
            <input v-model="editForm.specialty" required type="text" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
          </div>

          <div class="pt-3 flex justify-end gap-2 border-t border-[#E7ECE8]">
            <button type="button" @click="isEditModalOpen = false" class="px-4 py-2 text-xs font-semibold text-[#252A29]/60 hover:bg-[#F8F6F0] rounded-lg cursor-pointer">Cancel</button>
            <button type="submit" class="px-4 py-2 text-xs font-semibold text-white bg-[#16756F] hover:bg-[#073F3B] rounded-lg shadow-xs cursor-pointer">Update Profile</button>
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
  trainers: {
    type: Array,
    required: true
  },
  currentView: {
    type: String,
    default: 'directory'
  }
})

defineEmits(['open-add-page', 'navigate'])

const isCollapsed = ref(false)
const isMobileMenuOpen = ref(false)

// Liste d'entreprises de référence pour alimenter le Dropdown d'édition
const companyListReference = ref([
  { id: 1, name: 'Tech Advisory Ltd', email: 'contact@techadvisory.mu', countryCode: 'MU' },
  { id: 2, name: 'Data Insights Corp', email: 'info@datainsights.mg', countryCode: 'MG' },
  { id: 3, name: 'Cloud Partners Madagascar', email: 'sales@cloudpartners.mg', countryCode: 'MG' }
])

// Filtres
const searchQuery = ref('')
const selectedTypeCode = ref('ALL')
const selectedCountryCode = ref('ALL')
const selectedStatus = ref('ACTIVE')

const isAuditModalOpen = ref(false)
const selectedTrainerForAudit = ref(null)

const isEditModalOpen = ref(false)
const editForm = ref({
  id: null,
  firstName: '',
  lastName: '',
  email: '',
  phoneNumber: '',
  countryCode: 'MU',
  companyId: null,
  companyName: '',
  companyEmail: '',
  specialty: '',
  trainerTypeCode: 'EXTERNAL'
})

// Filtrage réactif
const filteredTrainers = computed(() => {
  return props.trainers.filter(t => {
    const query = searchQuery.value.toLowerCase().trim()
    const matchesSearch = !query || 
      `${t.firstName} ${t.lastName}`.toLowerCase().includes(query) ||
      t.email.toLowerCase().includes(query) ||
      (t.companyName && t.companyName.toLowerCase().includes(query)) ||
      t.specialty.toLowerCase().includes(query)

    const matchesType = selectedTypeCode.value === 'ALL' || t.trainerTypeCode === selectedTypeCode.value
    
    const trainerCountry = t.countryCode || (t.trainerTypeCode === 'INTERNAL' ? 'MU' : '')
    const matchesCountry = selectedCountryCode.value === 'ALL' || trainerCountry === selectedCountryCode.value
    
    const matchesStatus = selectedStatus.value === 'ALL' || 
      (selectedStatus.value === 'ACTIVE' && t.isActive) ||
      (selectedStatus.value === 'INACTIVE' && !t.isActive)

    return matchesSearch && matchesType && matchesCountry && matchesStatus
  })
})

const resetFilters = () => {
  searchQuery.value = ''
  selectedTypeCode.value = 'ALL'
  selectedCountryCode.value = 'ALL'
  selectedStatus.value = 'ACTIVE'
}

const openAuditModal = (trainer) => {
  selectedTrainerForAudit.value = trainer
  isAuditModalOpen.value = true
}

// LOGIQUE D'OUVERTURE ET PRÉ-REMPLISSAGE RIGOUREUX DE LA MODALE EDIT
const openEditModal = (trainer) => {
  // 1. Trouver l'ID de l'entreprise si seul le nom est fourni
  let foundCompany = companyListReference.value.find(c => c.id === trainer.companyId)
  if (!foundCompany && trainer.companyName) {
    foundCompany = companyListReference.value.find(c => c.name.toLowerCase() === trainer.companyName.toLowerCase())
  }

  // 2. Si l'entreprise n'existe pas dans le référentiel mock, on l'y ajoute pour que le select puisse l'afficher
  if (!foundCompany && trainer.companyName) {
    const newCompId = Date.now()
    foundCompany = {
      id: newCompId,
      name: trainer.companyName,
      email: trainer.companyEmail || '',
      countryCode: trainer.countryCode || 'MU'
    }
    companyListReference.value.push(foundCompany)
  }

  // 3. Charger et forcer toutes les valeurs dans le formulaire d'édition
  editForm.value = {
    id: trainer.id,
    firstName: trainer.firstName || '',
    lastName: trainer.lastName || '',
    email: trainer.email || '',
    phoneNumber: trainer.phoneNumber || '',
    countryCode: trainer.countryCode || 'MU',
    companyId: foundCompany ? foundCompany.id : (companyListReference.value[0]?.id || null),
    companyName: foundCompany ? foundCompany.name : (trainer.companyName || ''),
    companyEmail: foundCompany ? foundCompany.email : (trainer.companyEmail || ''),
    specialty: trainer.specialty || '',
    trainerTypeCode: trainer.trainerTypeCode || 'EXTERNAL'
  }

  isEditModalOpen.value = true
}

// Changement réactif d'entreprise dans le Select
const handleEditCompanyChange = () => {
  const comp = companyListReference.value.find(c => c.id === editForm.value.companyId)
  if (comp) {
    editForm.value.companyName = comp.name
    editForm.value.companyEmail = comp.email
  }
}

const saveEdit = () => {
  const index = props.trainers.findIndex(t => t.id === editForm.value.id)
  if (index !== -1) {
    props.trainers[index] = {
      ...props.trainers[index],
      ...editForm.value,
      phoneCode: editForm.value.countryCode === 'MG' ? '+261' : '+230'
    }
  }
  isEditModalOpen.value = false
}

const toggleStatus = (trainer) => { 
  trainer.isActive = !trainer.isActive 
}
</script>