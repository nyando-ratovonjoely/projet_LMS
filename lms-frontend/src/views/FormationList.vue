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
              Course Catalog
            </h1>
            <p class="hidden sm:block text-xs font-normal text-[#252A29]/60">
              Manage, publish and organize training programs for consultants
            </p>
          </div>
        </div>

        <button 
          @click="$emit('navigate', 'formation-form')" 
          class="bg-[#16756F] hover:bg-[#073F3B] text-white px-4 py-2.5 rounded-lg text-xs font-semibold shadow-xs flex items-center gap-2 transition-all cursor-pointer"
        >
          <svg class="w-4 h-4 stroke-[2]" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
          <span class="hidden sm:inline">Create Formation</span>
        </button>
      </header>

      <!-- Main Content -->
      <main class="p-6 sm:p-10 space-y-8 max-w-7xl w-full mx-auto">
        
        <!-- KPI Cards -->
        <div class="grid grid-cols-1 sm:grid-cols-3 gap-5">
          <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
            <div>
              <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Total Formations</p>
              <p class="text-2xl font-extrabold text-[#073F3B] mt-1">{{ formations.length }}</p>
            </div>
            <div class="w-10 h-10 rounded-xl bg-[#073F3B]/10 text-[#073F3B] flex items-center justify-center font-bold text-xs">
              📚
            </div>
          </div>

          <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
            <div>
              <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Published Catalog</p>
              <p class="text-2xl font-extrabold text-[#16756F] mt-1">
                {{ formations.filter(f => f.status === 'PUBLISHED').length }}
              </p>
            </div>
            <div class="w-10 h-10 rounded-xl bg-[#16756F]/10 text-[#16756F] flex items-center justify-center font-bold text-xs">
              ✅
            </div>
          </div>

          <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
            <div>
              <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Drafts in Progress</p>
              <p class="text-2xl font-extrabold text-[#D6A33A] mt-1">
                {{ formations.filter(f => f.status === 'DRAFT').length }}
              </p>
            </div>
            <div class="w-10 h-10 rounded-xl bg-[#D6A33A]/15 text-[#D6A33A] flex items-center justify-center font-bold text-xs">
              📝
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
                placeholder="Search formation title or description..." 
                class="w-full pl-10 pr-4 py-2 border border-[#E7ECE8] rounded-lg text-xs text-[#252A29] focus:outline-none focus:ring-2 focus:ring-[#16756F]"
              />
            </div>

            <select v-model="selectedCategory" class="border border-[#E7ECE8] rounded-lg px-3 py-2 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] cursor-pointer">
              <option value="ALL">All Categories</option>
              <option value="Technical">Technical</option>
              <option value="AI & Data">AI & Data</option>
              <option value="Leadership">Leadership</option>
              <option value="Sales">Sales</option>
            </select>

            <select v-model="selectedStatus" class="border border-[#E7ECE8] rounded-lg px-3 py-2 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] cursor-pointer font-semibold">
              <option value="ALL">All Statuses</option>
              <option value="PUBLISHED">Published Only</option>
              <option value="DRAFT">Drafts Only</option>
              <option value="ARCHIVED">Archived Only</option>
            </select>
          </div>
        </div>

        <!-- Grid / Cards des Formations -->
        <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          <div 
            v-for="formation in filteredFormations" 
            :key="formation.id"
            @click="$emit('view-formation', formation)"
            class="bg-white rounded-xl border border-[#E7ECE8] p-6 shadow-xs hover:shadow-md hover:border-[#16756F]/40 transition-all flex flex-col justify-between space-y-4 cursor-pointer"
          >
            <div class="space-y-3">
              <!-- Header Carte (Badge Statut + Durée) -->
              <div class="flex items-center justify-between">
                <span 
                  :class="{
                    'bg-[#16756F]/10 text-[#16756F] border-[#16756F]/30': formation.status === 'PUBLISHED',
                    'bg-[#D6A33A]/15 text-[#9E731C] border-[#D6A33A]/30': formation.status === 'DRAFT',
                    'bg-[#D9684A]/10 text-[#D9684A] border-[#D9684A]/30': formation.status === 'ARCHIVED'
                  }"
                  class="px-2.5 py-1 rounded-full text-[10px] font-bold border uppercase tracking-wider"
                >
                  {{ formation.status }}
                </span>
                <span class="text-[11px] font-semibold text-[#252A29]/50">
                  ⏱️ {{ formation.numberOfDays }} day(s)
                </span>
              </div>

              <!-- Titre & Catégorie -->
              <div>
                <h3 class="font-bold text-sm text-[#073F3B] leading-snug line-clamp-2">
                  {{ formation.title }}
                </h3>
                <p class="text-[11px] font-semibold text-[#16756F] mt-1">
                  Category: {{ formation.category }}
                </p>
              </div>

              <!-- Description -->
              <p class="text-xs text-[#252A29]/70 line-clamp-3 leading-relaxed">
                {{ formation.description || 'No description provided for this course.' }}
              </p>

              <!-- Badges Population Cible -->
              <div class="pt-2">
                <p class="text-[10px] font-bold text-[#252A29]/50 uppercase mb-1">Target Audience:</p>
                <div class="flex flex-wrap gap-1">
                  <span 
                    v-for="role in formation.targetPopulation" 
                    :key="role"
                    class="bg-[#F8F6F0] text-[#073F3B] text-[10px] px-2 py-0.5 rounded border border-[#E7ECE8]"
                  >
                    {{ role }}
                  </span>
                </div>
              </div>
            </div>

            <!-- Actions du bas de carte -->
            <div class="pt-4 border-t border-[#E7ECE8] flex items-center justify-between gap-2">
              <button 
                @click.stop="$emit('edit-formation', formation)"
                class="text-xs font-bold text-[#16756F] hover:underline cursor-pointer"
              >
                Edit Course
              </button>
              
              <div class="flex items-center gap-2">
                <button 
                  v-if="formation.status === 'DRAFT'"
                  @click.stop="$emit('publish-formation', formation.id)"
                  class="bg-[#073F3B] text-white text-[10px] font-bold px-3 py-1.5 rounded-lg hover:bg-[#16756F] transition-colors cursor-pointer"
                >
                  Publish
                </button>
                <button 
                  @click.stop="$emit('duplicate-formation', formation)"
                  class="text-[#252A29]/50 hover:text-[#073F3B] text-xs font-semibold cursor-pointer"
                  title="Duplicate Template"
                >
                  📋
                </button>
              </div>
            </div>

          </div>
        </div>

        <div v-if="filteredFormations.length === 0" class="p-12 text-center text-[#252A29]/40 text-sm bg-white rounded-xl border border-[#E7ECE8]">
          No courses match your filtering criteria.
        </div>

      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import Sidebar from '../components/Sidebar.vue'

const props = defineProps({
  currentView: { type: String, default: 'formation-list' },
  formations: { type: Array, required: true }
})

defineEmits(['navigate', 'edit-formation', 'view-formation', 'publish-formation', 'duplicate-formation'])

const isCollapsed = ref(false)
const isMobileMenuOpen = ref(false)

const searchQuery = ref('')
const selectedCategory = ref('ALL')
const selectedStatus = ref('ALL')

const filteredFormations = computed(() => {
  return props.formations.filter(f => {
    const matchesSearch = !searchQuery.value || 
      f.title.toLowerCase().includes(searchQuery.value.toLowerCase()) ||
      (f.description && f.description.toLowerCase().includes(searchQuery.value.toLowerCase()))

    const matchesCategory = selectedCategory.value === 'ALL' || f.category === selectedCategory.value
    const matchesStatus = selectedStatus.value === 'ALL' || f.status === selectedStatus.value

    return matchesSearch && matchesCategory && matchesStatus
  })
})
</script>