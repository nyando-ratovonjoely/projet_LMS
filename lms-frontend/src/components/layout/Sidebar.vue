<script setup>
import { ref, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { currentAdmin, logout } from '../../services/authService'

defineProps({
  isCollapsed: Boolean,
  isMobileMenuOpen: Boolean
})

defineEmits(['toggle-collapse', 'close-mobile-menu'])

const route = useRoute()
const router = useRouter()

// Admin connecté (chargé par le routeur) : nom complet et initiales
const adminName = computed(() =>
  currentAdmin.value ? `${currentAdmin.value.firstName} ${currentAdmin.value.lastName}` : '')
const adminInitials = computed(() =>
  currentAdmin.value ? (currentAdmin.value.firstName.charAt(0) + currentAdmin.value.lastName.charAt(0)).toUpperCase() : '')

// Déconnexion puis retour à la page de connexion (même si le backend ne répond pas)
const handleLogout = async () => {
  try {
    await logout()
  } finally {
    router.push('/login')
  }
}

const isCompanySection = (path) => path.startsWith('/companies')
const isFormationSection = (path) => path.startsWith('/formations')
const isTrainerSection = (path) => path.startsWith('/trainers')
const isSessionSection = (path) => path.startsWith('/sessions')
const isLearningPathSection = (path) => path.startsWith('/learning-paths')

// "Create Formation" stays active both when creating and when editing an existing formation
const isFormationCreateActive = ref(route.path === '/formations/new' || route.name === 'formation-edit')

// Automatically opens the submenu matching the active page
const isCompanySubmenuOpen = ref(isCompanySection(route.path))
const isFormationSubmenuOpen = ref(isFormationSection(route.path))
const isTrainerSubmenuOpen = ref(isTrainerSection(route.path))
const isSessionSubmenuOpen = ref(isSessionSection(route.path))
const isLearningPathSubmenuOpen = ref(isLearningPathSection(route.path))

// Reactive sync whenever navigation changes
watch(() => route.path, (path) => {
  isFormationCreateActive.value = path === '/formations/new' || route.name === 'formation-edit'
  if (isCompanySection(path)) isCompanySubmenuOpen.value = true
  else if (isFormationSection(path)) isFormationSubmenuOpen.value = true
  else if (isTrainerSection(path)) isTrainerSubmenuOpen.value = true
  else if (isSessionSection(path)) isSessionSubmenuOpen.value = true
  else if (isLearningPathSection(path)) isLearningPathSubmenuOpen.value = true
})
</script>

<template>
  <!-- Mobile backdrop -->
  <div
    v-if="isMobileMenuOpen"
    @click="$emit('close-mobile-menu')"
    class="fixed inset-0 bg-ink/80 backdrop-blur-xs z-30 lg:hidden transition-opacity duration-300"
  ></div>

  <!-- Sidebar Container -->
  <aside
    :class="[
      isCollapsed ? 'lg:w-20' : 'lg:w-64',
      isMobileMenuOpen ? 'translate-x-0 w-64' : '-translate-x-full lg:translate-x-0'
    ]"
    class="fixed lg:static inset-y-0 left-0 bg-ink text-white flex flex-col justify-between z-40 transition-colors duration-300 ease-in-out select-none border-r border-white/10"
  >
    <div class="overflow-y-auto">
      <!-- Header / Logo -->
      <!-- Même hauteur que l'en-tête des pages : 4.5rem de contenu + 1px de bordure -->
      <div class="h-[calc(4.5rem+1px)] flex items-center justify-between px-4 bg-ink-dark border-b border-white/10 sticky top-0 z-10">
        <div class="flex items-center gap-3 overflow-hidden">
          <div class="w-9 h-9 rounded-lg bg-gold flex items-center flex-shrink-0 justify-center font-bold text-ink text-lg shadow-xs">
            S
          </div>
          <div v-show="!isCollapsed || isMobileMenuOpen" class="transition-opacity duration-200">
            <h1 class="font-bold text-base leading-tight text-white tracking-wide">Spoon LMS</h1>
            <p class="text-xs text-gold font-semibold">Back-office</p>
          </div>
        </div>

        <button
          @click="$emit('toggle-collapse')"
          class="hidden lg:flex items-center justify-center w-7 h-7 rounded-md bg-white/5 hover:bg-white/15 text-white/70 hover:text-white transition-colors cursor-pointer"
          :title="isCollapsed ? 'Expand sidebar' : 'Collapse sidebar'"
        >
          <svg class="w-4 h-4 transition-transform duration-300" :class="{ 'rotate-180': isCollapsed }" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M11 19l-7-7 7-7m8 14l-7-7 7-7"/>
          </svg>
        </button>
      </div>

      <!-- Navigation Links -->
      <nav class="mt-4 px-3 space-y-1 pb-4">

        <!-- Dashboard -->
        <RouterLink
          to="/dashboard"
          @click="$emit('close-mobile-menu')"
          :class="route.path === '/dashboard' ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white'"
          class="w-full flex items-center gap-3 px-3 py-2.5 text-xs font-medium rounded-lg hover:bg-white/5 transition-colors group cursor-pointer"
        >
          <svg class="w-5 h-5 flex-shrink-0" :class="route.path === '/dashboard' ? 'text-gold' : 'text-white/50 group-hover:text-white'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2V6zM14 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2V6zM4 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2v-2zM14 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2v-2z"/>
          </svg>
          <span v-show="!isCollapsed || isMobileMenuOpen" class="truncate" title="Dashboard">Dashboard</span>
        </RouterLink>

        <!-- Activity log (un seul lien, sans sous-menu : même style que Dashboard) -->
        <RouterLink
          to="/activity-log"
          @click="$emit('close-mobile-menu')"
          :class="route.path === '/activity-log' ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white'"
          class="w-full flex items-center gap-3 px-3 py-2.5 text-xs font-medium rounded-lg hover:bg-white/5 transition-colors group cursor-pointer"
        >
          <svg class="w-5 h-5 flex-shrink-0" :class="route.path === '/activity-log' ? 'text-gold' : 'text-white/50 group-hover:text-white'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2m-6 9l2 2 4-4"/>
          </svg>
          <span v-show="!isCollapsed || isMobileMenuOpen" class="truncate" title="Activity log">Activity log</span>
        </RouterLink>

        <!-- Administrators (un seul lien, sans sous-menu : même style que Dashboard) -->
        <RouterLink
          to="/administrators"
          @click="$emit('close-mobile-menu')"
          :class="route.path === '/administrators' ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white'"
          class="w-full flex items-center gap-3 px-3 py-2.5 text-xs font-medium rounded-lg hover:bg-white/5 transition-colors group cursor-pointer"
        >
          <svg class="w-5 h-5 flex-shrink-0" :class="route.path === '/administrators' ? 'text-gold' : 'text-white/50 group-hover:text-white'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z"/>
          </svg>
          <span v-show="!isCollapsed || isMobileMenuOpen" class="truncate" title="Administrators">Administrators</span>
        </RouterLink>

        <!-- SECTION: Companies -->
        <div class="space-y-1">
          <button
            @click="isCompanySubmenuOpen = !isCompanySubmenuOpen"
            :class="isCompanySubmenuOpen ? 'text-white bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
            class="w-full flex items-center justify-between px-3 py-2.5 text-xs font-medium rounded-lg transition-colors cursor-pointer group"
          >
            <div class="flex items-center gap-3 min-w-0">
              <svg class="w-5 h-5 flex-shrink-0" :class="isCompanySubmenuOpen ? 'text-gold' : 'text-white/50 group-hover:text-white'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 21h18M5 21V7l8-4v18M19 21V11l-6-4m-4 6h.01M9 16h.01M9 12h.01"/>
              </svg>
              <span v-show="!isCollapsed || isMobileMenuOpen" class="truncate" title="Companies">Companies</span>
            </div>
            <svg
              v-show="!isCollapsed || isMobileMenuOpen"
              class="w-3.5 h-3.5 text-white/50 transition-transform duration-200"
              :class="{ 'rotate-180': isCompanySubmenuOpen }"
              fill="none" stroke="currentColor" viewBox="0 0 24 24"
            >
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
            </svg>
          </button>

          <!-- Companies Submenu -->
          <div v-show="(isCompanySubmenuOpen && !isCollapsed) || (isCompanySubmenuOpen && isMobileMenuOpen)" class="pl-9 space-y-1 pt-1">
            <RouterLink
              to="/companies"
              @click="$emit('close-mobile-menu')"
              :class="route.path === '/companies' ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
              class="w-full text-left py-2 px-2.5 rounded-md text-xs transition-colors flex items-center gap-2 cursor-pointer"
            >
              <span class="w-1.5 h-1.5 rounded-full bg-current"></span>
              Company list
            </RouterLink>
            <RouterLink
              to="/companies/new"
              @click="$emit('close-mobile-menu')"
              :class="route.path === '/companies/new' ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
              class="w-full text-left py-2 px-2.5 rounded-md text-xs transition-colors flex items-center gap-2 cursor-pointer"
            >
              <span class="w-1.5 h-1.5 rounded-full bg-current"></span>
              Add company
            </RouterLink>
          </div>
        </div>

        <!-- SECTION: Trainers -->
        <div class="space-y-1">
          <button
            @click="isTrainerSubmenuOpen = !isTrainerSubmenuOpen"
            :class="isTrainerSubmenuOpen ? 'text-white bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
            class="w-full flex items-center justify-between px-3 py-2.5 text-xs font-medium rounded-lg transition-colors cursor-pointer group"
          >
            <div class="flex items-center gap-3 min-w-0">
              <svg class="w-5 h-5 flex-shrink-0" :class="isTrainerSubmenuOpen ? 'text-gold' : 'text-white/50 group-hover:text-white'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17 20h5v-2a3 3 0 00-5.356-1.857M17 20H7m10 0v-2c0-.656-.126-1.283-.356-1.857M7 20H2v-2a3 3 0 015.356-1.857M7 20v-2c0-.656.126-1.283.356-1.857m0 0a5.002 5.002 0 019.288 0M15 7a3 3 0 11-6 0 3 3 0 016 0zm6 3a2 2 0 11-4 0 2 2 0 014 0zM7 10a2 2 0 11-4 0 2 2 0 014 0z"/>
              </svg>
              <span v-show="!isCollapsed || isMobileMenuOpen" class="truncate" title="Trainers">Trainers</span>
            </div>
            <svg
              v-show="!isCollapsed || isMobileMenuOpen"
              class="w-3.5 h-3.5 text-white/50 transition-transform duration-200"
              :class="{ 'rotate-180': isTrainerSubmenuOpen }"
              fill="none" stroke="currentColor" viewBox="0 0 24 24"
            >
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
            </svg>
          </button>

          <!-- Trainers Submenu -->
          <div v-show="(isTrainerSubmenuOpen && !isCollapsed) || (isTrainerSubmenuOpen && isMobileMenuOpen)" class="pl-9 space-y-1 pt-1">
            <RouterLink
              to="/trainers"
              @click="$emit('close-mobile-menu')"
              :class="route.path === '/trainers' ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
              class="w-full text-left py-2 px-2.5 rounded-md text-xs transition-colors flex items-center gap-2 cursor-pointer"
            >
              <span class="w-1.5 h-1.5 rounded-full bg-current"></span>
              Trainer list
            </RouterLink>
            <RouterLink
              to="/trainers/new"
              @click="$emit('close-mobile-menu')"
              :class="route.path === '/trainers/new' ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
              class="w-full text-left py-2 px-2.5 rounded-md text-xs transition-colors flex items-center gap-2 cursor-pointer"
            >
              <span class="w-1.5 h-1.5 rounded-full bg-current"></span>
              Add trainer
            </RouterLink>
          </div>
        </div>

        <!-- SECTION: Formations (Courses) -->
        <div class="space-y-1">
          <button
            @click="isFormationSubmenuOpen = !isFormationSubmenuOpen"
            :class="isFormationSubmenuOpen ? 'text-white bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
            class="w-full flex items-center justify-between px-3 py-2.5 text-xs font-medium rounded-lg transition-colors cursor-pointer group"
          >
            <div class="flex items-center gap-3 min-w-0">
              <svg class="w-5 h-5 flex-shrink-0" :class="isFormationSubmenuOpen ? 'text-gold' : 'text-white/50 group-hover:text-white'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253"/>
              </svg>
              <span v-show="!isCollapsed || isMobileMenuOpen" class="truncate" title="Trainings">Trainings</span>
            </div>
            <svg
              v-show="!isCollapsed || isMobileMenuOpen"
              class="w-3.5 h-3.5 text-white/50 transition-transform duration-200"
              :class="{ 'rotate-180': isFormationSubmenuOpen }"
              fill="none" stroke="currentColor" viewBox="0 0 24 24"
            >
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
            </svg>
          </button>

          <!-- Formations Submenu -->
          <div v-show="(isFormationSubmenuOpen && !isCollapsed) || (isFormationSubmenuOpen && isMobileMenuOpen)" class="pl-9 space-y-1 pt-1">
            <RouterLink
              to="/formations"
              @click="$emit('close-mobile-menu')"
              :class="route.path === '/formations' ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
              class="w-full text-left py-2 px-2.5 rounded-md text-xs transition-colors flex items-center gap-2 cursor-pointer"
            >
              <span class="w-1.5 h-1.5 rounded-full bg-current"></span>
              Catalog
            </RouterLink>
            <RouterLink
              to="/formations/new"
              @click="$emit('close-mobile-menu')"
              :class="isFormationCreateActive ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
              class="w-full text-left py-2 px-2.5 rounded-md text-xs transition-colors flex items-center gap-2 cursor-pointer"
            >
              <span class="w-1.5 h-1.5 rounded-full bg-current"></span>
              Add training
            </RouterLink>
          </div>
        </div>

        <!-- SECTION Sessions -->
        <div class="space-y-1">
          <button
            @click="isSessionSubmenuOpen = !isSessionSubmenuOpen"
            :class="isSessionSubmenuOpen ? 'text-white bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
            class="w-full flex items-center justify-between px-3 py-2.5 text-xs font-medium rounded-lg transition-colors cursor-pointer group"
          >
            <div class="flex items-center gap-3 min-w-0">
              <svg class="w-5 h-5 flex-shrink-0" :class="isSessionSubmenuOpen ? 'text-gold' : 'text-white/50 group-hover:text-white'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z"/>
              </svg>
              <span v-show="!isCollapsed || isMobileMenuOpen" class="truncate" title="Sessions">Sessions</span>
            </div>
            <svg
              v-show="!isCollapsed || isMobileMenuOpen"
              class="w-3.5 h-3.5 text-white/50 transition-transform duration-200"
              :class="{ 'rotate-180': isSessionSubmenuOpen }"
              fill="none" stroke="currentColor" viewBox="0 0 24 24"
            >
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
            </svg>
          </button>

          <!-- Sessions Submenu -->
          <div v-show="(isSessionSubmenuOpen && !isCollapsed) || (isSessionSubmenuOpen && isMobileMenuOpen)" class="pl-9 space-y-1 pt-1">
            <RouterLink
              to="/sessions"
              @click="$emit('close-mobile-menu')"
              :class="route.path === '/sessions' ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
              class="w-full text-left py-2 px-2.5 rounded-md text-xs transition-colors flex items-center gap-2 cursor-pointer"
            >
              <span class="w-1.5 h-1.5 rounded-full bg-current"></span>
              Session list
            </RouterLink>
            <RouterLink
              to="/sessions/new"
              @click="$emit('close-mobile-menu')"
              :class="route.path === '/sessions/new' ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
              class="w-full text-left py-2 px-2.5 rounded-md text-xs transition-colors flex items-center gap-2 cursor-pointer"
            >
              <span class="w-1.5 h-1.5 rounded-full bg-current"></span>
              Add session
            </RouterLink>
          </div>
        </div>

        <!-- SECTION Learning Path -->
        <div class="space-y-1">
          <button
            @click="isLearningPathSubmenuOpen = !isLearningPathSubmenuOpen"
            :class="isLearningPathSubmenuOpen ? 'text-white bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
            class="w-full flex items-center justify-between px-3 py-2.5 text-xs font-medium rounded-lg transition-colors cursor-pointer group"
          >
            <div class="flex items-center gap-3 min-w-0">
              <svg class="w-5 h-5 flex-shrink-0" :class="isLearningPathSubmenuOpen ? 'text-gold' : 'text-white/50 group-hover:text-white'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 20l-5.447-2.724A1 1 0 013 16.382V5.618a1 1 0 011.447-.894L9 7m0 13l6-3m-6 3V7m6 10l4.553 2.276A1 1 0 0021 18.382V7.618a1 1 0 00-.553-.894L15 4m0 13V4m0 0L9 7"/>
              </svg>
              <span v-show="!isCollapsed || isMobileMenuOpen" class="truncate" title="Learning Paths">Learning paths</span>
            </div>
            <svg
              v-show="!isCollapsed || isMobileMenuOpen"
              class="w-3.5 h-3.5 text-white/50 transition-transform duration-200"
              :class="{ 'rotate-180': isLearningPathSubmenuOpen }"
              fill="none" stroke="currentColor" viewBox="0 0 24 24"
            >
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
            </svg>
          </button>

          <!-- Learning Path Submenu -->
          <div v-show="(isLearningPathSubmenuOpen && !isCollapsed) || (isLearningPathSubmenuOpen && isMobileMenuOpen)" class="pl-9 space-y-1 pt-1">
            <RouterLink
              to="/learning-paths"
              @click="$emit('close-mobile-menu')"
              :class="route.path === '/learning-paths' ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
              class="w-full text-left py-2 px-2.5 rounded-md text-xs transition-colors flex items-center gap-2 cursor-pointer"
            >
              <span class="w-1.5 h-1.5 rounded-full bg-current"></span>
              Learning path list
            </RouterLink>
            <RouterLink
              to="/learning-paths/new"
              @click="$emit('close-mobile-menu')"
              :class="route.path === '/learning-paths/new' ? 'text-gold font-bold bg-white/5' : 'text-white/70 hover:text-white hover:bg-white/5'"
              class="w-full text-left py-2 px-2.5 rounded-md text-xs transition-colors flex items-center gap-2 cursor-pointer"
            >
              <span class="w-1.5 h-1.5 rounded-full bg-current"></span>
              Add learning path
            </RouterLink>
          </div>
        </div>

      </nav>
    </div>

    <!-- User (Footer) -->
    <div class="p-3 border-t border-white/10 bg-ink-dark">
      <div class="flex items-center justify-between gap-2">
        <div class="flex items-center gap-2.5 min-w-0">
          <div class="w-8 h-8 rounded-full bg-coral text-white font-bold flex items-center justify-center text-xs flex-shrink-0 shadow-xs">
            {{ adminInitials }}
          </div>
          <div v-show="!isCollapsed || isMobileMenuOpen" class="min-w-0 truncate">
            <p class="text-xs font-semibold text-white truncate" :title="adminName">{{ adminName }}</p>
            <p class="text-[11px] text-white/50 truncate">Spoon Consulting</p>
          </div>
        </div>

        <!-- Déconnexion -->
        <button
          v-show="!isCollapsed || isMobileMenuOpen"
          @click="handleLogout"
          class="flex items-center justify-center w-7 h-7 rounded-md bg-white/5 hover:bg-white/15 text-white/70 hover:text-white transition-colors cursor-pointer flex-shrink-0"
          title="Logout"
          aria-label="Logout"
        >
          <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1"/></svg>
        </button>
      </div>
    </div>
  </aside>
</template>
