<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import MainLayout from '../../layouts/MainLayout.vue'
import { showToast } from '../../components/Toast.vue'
import Pagination from '../../components/Pagination.vue'
import HistoryTable from '../../components/history/HistoryTable.vue'
import HistoryTimeline from '../../components/history/HistoryTimeline.vue'
import { getErrorMessage, getFieldErrors } from '../../services/api'
import { currentAdmin } from '../../services/authService'
import { getAdmins, createAdmin, activateAdmin, deactivateAdmin } from '../../services/adminService'

// ----- Données de la page -----
const admins = ref([])   // admins venant de l'API
const loading = ref(true)
const errorMessage = ref('')

onMounted(async () => {
  try {
    admins.value = await getAdmins()
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
})

// ----- Filtres -----
const searchQuery = ref('')
const selectedStatus = ref('ALL')

// Admins affichés après les filtres
const filteredAdmins = computed(() => {
  return admins.value.filter(a => {
    const query = searchQuery.value.toLowerCase().trim()
    const matchesSearch = !query ||
      `${a.firstName} ${a.lastName}`.toLowerCase().includes(query) ||
      a.email.toLowerCase().includes(query)
    const matchesStatus = selectedStatus.value === 'ALL' || a.statusCode === selectedStatus.value
    return matchesSearch && matchesStatus
  })
})

const resetFilters = () => {
  searchQuery.value = ''
  selectedStatus.value = 'ALL'
}

// L'admin connecté : son bouton Disable est caché (le backend refuse de toute façon)
const isCurrentAdmin = (admin) => currentAdmin.value && currentAdmin.value.id === admin.id

// Date d'ajout lisible
const formatDate = (date) => new Date(date).toLocaleDateString()

// ----- Activer / désactiver -----
const toggleStatus = async (admin) => {
  errorMessage.value = ''
  const wasActive = admin.statusCode === 'ACTIVE'
  try {
    if (wasActive) {
      await deactivateAdmin(admin.id)
    } else {
      await activateAdmin(admin.id)
    }
    admins.value = await getAdmins()   // on recharge la liste
    showToast(wasActive ? 'Administrator deactivated.' : 'Administrator reactivated.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
}

// ----- Ajout (petite fenêtre) -----
const showAddDialog = ref(false)
const newEmail = ref('')
const addError = ref('')   // message affiché sous le champ
const adding = ref(false)

const openAddDialog = () => {
  newEmail.value = ''
  addError.value = ''
  showAddDialog.value = true
}

const closeAddDialog = () => {
  showAddDialog.value = false
}

const addAdmin = async () => {
  addError.value = ''
  adding.value = true
  try {
    await createAdmin(newEmail.value)
    admins.value = await getAdmins()
    showAddDialog.value = false
    showToast('Administrator added.')
  } catch (error) {
    // Erreur du champ email (format, email déjà utilisé…) ou message général
    addError.value = getFieldErrors(error).email || getErrorMessage(error)
  } finally {
    adding.value = false
  }
}

// ----- Historique (fenêtre modale) -----
const historyAdmin = ref(null)   // null = fenêtre fermée

const openHistory = (admin) => {
  historyAdmin.value = admin
}

const closeHistory = () => {
  historyAdmin.value = null
}

// Noms lisibles des champs de l'historique
const historyLabels = {
  firstName: 'First Name',
  lastName: 'Last Name',
  email: 'Email'
}

// ----- Pagination (dans le navigateur : on découpe la liste filtrée) -----
const PAGE_SIZE = 10
const currentPage = ref(1)

const pagedAdmins = computed(() =>
  filteredAdmins.value.slice((currentPage.value - 1) * PAGE_SIZE, currentPage.value * PAGE_SIZE)
)

// Nouvelle recherche ou nouveau filtre → retour à la page 1
watch([searchQuery, selectedStatus], () => {
  currentPage.value = 1
})

// La liste a rétréci → dernière page qui existe encore
watch(() => filteredAdmins.value.length, (length) => {
  const lastPage = Math.max(1, Math.ceil(length / PAGE_SIZE))
  if (currentPage.value > lastPage) currentPage.value = lastPage
})
</script>

<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <!-- Top Bar -->
    <header class="bg-gradient-to-r from-white via-white to-cream border-b border-mist sticky top-0 z-10 shadow-xs">
      <div class="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 min-h-[4.5rem] py-3 flex flex-wrap items-center justify-between gap-x-4 gap-y-3">
      <div class="flex items-center gap-4">
        <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink/70 hover:bg-cream focus:outline-none">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>

        <!-- Icône de la section (même icône que dans le menu) -->
        <div class="hidden sm:flex text-primary flex-shrink-0">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z"/></svg>
        </div>
        <div class="space-y-0.5">
          <h1 class="text-xl font-bold tracking-tight text-ink leading-tight">
            Administrators
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/50">
            People who can sign in with Salesforce
          </p>
        </div>
      </div>

      <div class="flex items-center gap-3">
        <button
          type="button"
          @click="openAddDialog"
          class="bg-primary hover:bg-primary-dark text-white px-4 py-2.5 rounded-lg text-xs font-semibold shadow-xs flex items-center gap-2 transition-colors cursor-pointer"
        >
          <svg class="w-4 h-4 stroke-[2]" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
          <span class="hidden sm:inline">Add administrator</span>
        </button>
      </div>
      </div>
    </header>

    <!-- Main Body -->
    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pt-4 pb-6 sm:pt-5 sm:pb-8 space-y-4">

      <!-- Message d'erreur -->
      <div v-if="errorMessage" class="sticky top-[calc(4.5rem+1px)] z-[5] bg-white border border-coral/40 border-l-4 border-l-coral text-coral shadow-sm text-xs font-semibold rounded-lg p-4">
        {{ errorMessage }}
      </div>

      <!-- Filter & Search Toolbar -->
      <div class="bg-white p-4 rounded-lg shadow-xs border border-mist flex flex-col md:flex-row gap-3 items-stretch md:items-center justify-between">
        <div class="flex flex-col sm:flex-row gap-3 items-stretch sm:items-center flex-1">

          <div class="relative flex-1">
            <span class="absolute inset-y-0 left-0 flex items-center pl-3.5 pointer-events-none text-ink/40">
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"/></svg>
            </span>
            <input
              v-model="searchQuery"
              type="text"
              placeholder="Search by name or email..."
              class="w-full pl-10 pr-4 py-2 border border-mist rounded-md text-xs text-ink focus:outline-none focus:ring-2 focus:ring-primary focus:border-transparent transition-colors placeholder:text-ink/40"
            />
          </div>

          <select v-model="selectedStatus" class="border border-mist rounded-md px-3 py-2 text-xs text-ink bg-white focus:outline-none focus:ring-2 focus:ring-primary cursor-pointer font-semibold">
            <option value="ALL">All statuses</option>
            <option value="ACTIVE">Active only</option>
            <option value="INACTIVE">Inactive only</option>
          </select>

          <button
            v-if="searchQuery || selectedStatus !== 'ALL'"
            @click="resetFilters"
            class="text-xs font-semibold text-coral hover:underline px-2 py-1 cursor-pointer"
          >
            Reset
          </button>
        </div>
      </div>

      <!-- Data Table -->
      <div class="bg-white rounded-lg shadow-xs border border-mist overflow-hidden">
        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse min-w-[700px]">
            <thead class="bg-cream border-b border-mist text-xs font-bold text-primary-dark uppercase tracking-wider">
              <tr>
                <th class="py-4 px-6">Administrator</th>
                <th class="py-4 px-6">Email</th>
                <th class="py-4 px-6">Status</th>
                <th class="py-4 px-6">Added on</th>
                <th class="py-4 px-6 text-right">Actions</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-mist/60 text-sm">
              <tr v-for="admin in pagedAdmins" :key="admin.id" class="hover:bg-cream/50 transition-colors">
                <!-- Admin -->
                <td class="py-4 px-6">
                  <div class="flex items-center gap-3.5">
                    <div class="w-9 h-9 rounded-full bg-primary-dark/10 text-primary-dark font-bold flex items-center justify-center text-xs flex-shrink-0">
                      {{ admin.firstName.charAt(0) }}{{ admin.lastName.charAt(0) }}
                    </div>
                    <div class="min-w-0">
                      <p class="font-semibold text-primary-dark truncate" :title="`${admin.firstName} ${admin.lastName}`">
                        {{ admin.firstName }} {{ admin.lastName }}
                      </p>
                      <p v-if="isCurrentAdmin(admin)" class="text-[11px] text-ink/50 font-medium">You</p>
                    </div>
                  </div>
                </td>

                <!-- Email -->
                <td class="py-4 px-6 text-xs text-ink/70">
                  <span class="truncate" :title="admin.email">{{ admin.email }}</span>
                </td>

                <!-- Statut -->
                <td class="py-4 px-6">
                  <span class="inline-flex items-center gap-2 text-xs font-semibold">
                    <span :class="admin.statusCode === 'ACTIVE' ? 'bg-primary' : 'bg-coral'" class="w-2 h-2 rounded-full"></span>
                    <span :class="admin.statusCode === 'ACTIVE' ? 'text-primary' : 'text-coral'">
                      {{ admin.statusLabel }}
                    </span>
                  </span>
                </td>

                <!-- Date d'ajout -->
                <td class="py-4 px-6 text-xs text-ink/70">
                  {{ formatDate(admin.createdAt) }}
                </td>

                <!-- Actions -->
                <td class="py-4 px-6 text-right whitespace-nowrap">
                  <div class="inline-flex items-center justify-end gap-1">
                  <button @click="openHistory(admin)" class="text-ink/40 hover:text-primary-dark p-1 transition-colors cursor-pointer" title="History" aria-label="History">
                    <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
                  </button>
                  <!-- Pas de bouton Disable sur sa propre ligne -->
                  <button v-if="!isCurrentAdmin(admin)" @click="toggleStatus(admin)"
                    :title="admin.statusCode === 'ACTIVE' ? 'Disable' : 'Enable'" :aria-label="admin.statusCode === 'ACTIVE' ? 'Disable' : 'Enable'"
                    :class="admin.statusCode === 'ACTIVE' ? 'text-coral/80 hover:text-coral' : 'text-ink/40 hover:text-primary'"
                    class="p-1 transition-colors cursor-pointer">
                    <svg v-if="admin.statusCode === 'ACTIVE'" class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M18.364 18.364A9 9 0 005.636 5.636m12.728 12.728A9 9 0 015.636 5.636m12.728 12.728L5.636 5.636"/></svg>
                    <svg v-else class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
                  </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-if="loading" class="p-12 text-center text-ink/40 text-sm">
          Loading...
        </div>
        <div v-else-if="filteredAdmins.length === 0" class="p-12 text-center text-ink/40 text-sm">
          No administrator matches your filtering criteria.
        </div>
      </div>

      <!-- Pagination de la liste filtrée -->
      <Pagination v-model:page="currentPage" :page-size="PAGE_SIZE" :total="filteredAdmins.length" />

      <!-- Fenêtre d'ajout : seulement l'email (prénom et nom déduits par le backend) -->
      <div v-if="showAddDialog"
           class="fixed inset-0 z-50 bg-ink/40 flex items-center justify-center p-4"
           @click.self="closeAddDialog">
        <div class="bg-cream rounded-lg w-full max-w-md shadow-lg">
          <div class="flex items-center justify-between px-6 py-4 border-b border-mist bg-white rounded-t-lg">
            <h2 class="text-sm font-bold text-primary-dark">Add administrator</h2>
            <button @click="closeAddDialog" class="text-ink/50 hover:text-ink cursor-pointer p-1" aria-label="Close"><svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12"/></svg></button>
          </div>
          <form @submit.prevent="addAdmin" class="p-6 space-y-3">
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Salesforce email <span class="text-coral">*</span></label>
              <input v-model="newEmail" required type="email" placeholder="e.g. firstname.lastname@spoonconsulting.com"
                class="w-full border border-mist rounded-md p-3 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none"/>
              <p v-if="addError" class="text-[11px] text-coral mt-1">{{ addError }}</p>
              <p class="text-[11px] text-ink/50 mt-1">The first name and the last name are taken from the email.</p>
            </div>
            <div class="flex justify-end gap-2 pt-2">
              <button type="button" @click="closeAddDialog"
                class="px-4 py-2 rounded-lg text-xs font-semibold border border-mist bg-white text-ink/70 hover:bg-cream transition-colors cursor-pointer">
                Cancel
              </button>
              <button type="submit" :disabled="adding"
                class="px-4 py-2 rounded-lg text-xs font-semibold bg-primary text-white hover:bg-primary-dark transition-colors cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed">
                {{ adding ? 'Adding...' : 'Add' }}
              </button>
            </div>
          </form>
        </div>
      </div>

      <!-- Fenêtre de l'historique -->
      <div v-if="historyAdmin"
           class="fixed inset-0 z-50 bg-ink/40 flex items-center justify-center p-4"
           @click.self="closeHistory">
        <div class="bg-cream rounded-lg w-full max-w-4xl max-h-[85vh] overflow-y-auto shadow-lg">
          <div class="flex items-center justify-between px-6 py-4 border-b border-mist bg-white rounded-t-lg">
            <h2 class="text-sm font-bold text-primary-dark">
              History — {{ historyAdmin.firstName }} {{ historyAdmin.lastName }}
            </h2>
            <button @click="closeHistory" class="text-ink/50 hover:text-ink cursor-pointer p-1" aria-label="Close"><svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12"/></svg></button>
          </div>
          <div class="p-4 space-y-4">
            <!-- Changements de statut (désactivation / réactivation), au-dessus du tableau du contenu -->
            <HistoryTimeline status-only entity="ADMIN" :entity-id="historyAdmin.id" />
            <HistoryTable entity="ADMIN" :entity-id="historyAdmin.id" :labels="historyLabels" />
          </div>
        </div>
      </div>

    </main>
  </MainLayout>
</template>
