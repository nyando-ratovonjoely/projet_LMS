<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <!-- Top Bar -->
    <header class="h-28 bg-white border-b border-[#E7ECE8] px-6 sm:px-12 flex items-center justify-between sticky top-0 z-10 shadow-xs">
      <div class="flex items-center gap-4">
        <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-[#252A29] hover:bg-[#F8F6F0]">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>

        <div class="space-y-0.5">
          <h1 class="text-base sm:text-lg font-bold text-[#073F3B] uppercase tracking-wider leading-tight">
            Learning Paths
          </h1>
          <p class="hidden sm:block text-xs font-normal text-[#252A29]/60">
            Ordered sequences of existing formations for structured learning
          </p>
        </div>
      </div>

      <RouterLink
        to="/learning-paths/new"
        class="bg-[#16756F] hover:bg-[#073F3B] text-white px-4 py-2.5 rounded-lg text-xs font-semibold shadow-xs flex items-center gap-2 transition-all cursor-pointer"
      >
        <svg class="w-4 h-4 stroke-[2]" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
        <span class="hidden sm:inline">Create Learning Path</span>
      </RouterLink>
    </header>

    <!-- Main Body -->
    <main class="p-6 sm:p-10 space-y-8 max-w-5xl w-full mx-auto">

      <!-- KPI Cards -->
      <div class="grid grid-cols-1 sm:grid-cols-2 gap-5">
        <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
          <div>
            <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Total Learning Paths</p>
            <p class="text-2xl font-extrabold text-[#073F3B] mt-1">{{ learningPathsStore.learningPaths.length }}</p>
          </div>
          <div class="w-10 h-10 rounded-xl bg-[#073F3B]/10 text-[#073F3B] flex items-center justify-center font-bold text-xs">🧭</div>
        </div>

        <div class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs flex items-center justify-between">
          <div>
            <p class="text-[11px] font-bold uppercase tracking-wider text-[#252A29]/50">Formations Covered</p>
            <p class="text-2xl font-extrabold text-[#16756F] mt-1">{{ coveredFormationsCount }}</p>
          </div>
          <div class="w-10 h-10 rounded-xl bg-[#16756F]/10 text-[#16756F] flex items-center justify-center font-bold text-xs">📚</div>
        </div>
      </div>

      <!-- Search Toolbar -->
      <div class="bg-white p-4 rounded-xl shadow-xs border border-[#E7ECE8] flex items-center gap-3">
        <div class="relative flex-1">
          <span class="absolute inset-y-0 left-0 flex items-center pl-3.5 pointer-events-none text-[#252A29]/40">
            <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"/></svg>
          </span>
          <input
            v-model="searchQuery"
            type="text"
            placeholder="Search by path name..."
            class="w-full pl-10 pr-4 py-2 border border-[#E7ECE8] rounded-lg text-xs text-[#252A29] focus:outline-none focus:ring-2 focus:ring-[#16756F]"
          />
        </div>
      </div>

      <!-- Learning Paths List (accordion cards) -->
      <div class="space-y-3">
        <div v-if="learningPathsStore.learningPaths.length === 0" class="p-12 text-center text-[#252A29]/40 text-sm bg-white rounded-xl border border-[#E7ECE8]">
          No learning path created yet. Click "Create Learning Path" to build your first one.
        </div>
        <div v-else-if="filteredPaths.length === 0" class="p-12 text-center text-[#252A29]/40 text-sm bg-white rounded-xl border border-[#E7ECE8]">
          No learning path matches your search.
        </div>

        <div v-for="path in filteredPaths" :key="path.id" class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs overflow-hidden">
          <button
            type="button"
            @click="toggleOpen(path.id)"
            class="w-full flex items-center justify-between gap-3 px-5 py-4 text-left cursor-pointer hover:bg-[#F8F6F0]/50 transition-colors"
          >
            <div class="min-w-0">
              <p class="text-sm font-bold text-[#073F3B] truncate">{{ path.name }}</p>
              <p v-if="path.description" class="text-xs text-[#252A29]/50 mt-0.5 truncate">{{ path.description }}</p>
            </div>
            <div class="flex items-center gap-3 flex-shrink-0">
              <span class="text-[10px] font-bold text-[#252A29]/50 uppercase">
                {{ path.sections.length }} section(s) · {{ totalFormations(path) }} formation(s)
              </span>
              <svg :class="isOpen(path.id) ? 'rotate-180' : ''" class="w-3.5 h-3.5 text-[#252A29]/40 transition-transform" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
              </svg>
            </div>
          </button>

          <div v-if="isOpen(path.id)" class="px-5 pb-4 border-t border-[#E7ECE8]/60 pt-3 space-y-4">

            <div v-if="totalFormations(path) === 0" class="text-xs text-[#252A29]/40 italic">
              None of the formations in this path exist anymore.
            </div>

            <div v-for="(section, si) in path.sections" :key="section.id" class="space-y-2">
              <p class="text-[10px] font-bold text-[#073F3B] uppercase tracking-wider">
                {{ si + 1 }}. {{ section.title }}
              </p>
              <ol class="space-y-2">
                <li v-for="(f, fi) in sectionFormations(section)" :key="f.id" class="flex items-center gap-3 bg-[#F8F6F0] border border-[#E7ECE8] rounded-lg px-3 py-2">
                  <span class="w-6 h-6 rounded-md bg-[#16756F] text-white text-[10px] font-bold flex items-center justify-center flex-shrink-0">
                    {{ si + 1 }}.{{ fi + 1 }}
                  </span>
                  <div class="min-w-0 flex-1">
                    <RouterLink :to="`/formations/${f.id}`" class="text-xs font-semibold text-[#073F3B] hover:underline truncate text-left block">
                      {{ f.title }}
                    </RouterLink>
                    <p class="text-[10px] text-[#252A29]/50">{{ f.category }} · {{ f.numberOfDays }} day(s)</p>
                  </div>
                </li>
              </ol>
            </div>

            <div class="pt-2 flex justify-end">
              <button @click="learningPathsStore.deleteLearningPath(path.id)" class="text-[#D9684A] text-xs font-semibold hover:underline cursor-pointer">
                Delete this path
              </button>
            </div>
          </div>
        </div>
      </div>

    </main>
  </MainLayout>
</template>

<script setup>
import { ref, computed } from 'vue'
import MainLayout from '../../layouts/MainLayout.vue'
import { useLearningPathsStore } from '../../stores/learningPaths'
import { useFormationsStore } from '../../stores/formations'

const learningPathsStore = useLearningPathsStore()
const formationsStore = useFormationsStore()

const searchQuery = ref('')

const filteredPaths = computed(() => {
  const query = searchQuery.value.toLowerCase().trim()
  if (!query) return learningPathsStore.learningPaths
  return learningPathsStore.learningPaths.filter(p => p.name.toLowerCase().includes(query))
})

const sectionFormations = (section) => {
  return section.formationIds
    .map(id => formationsStore.getFormationById(id))
    .filter(Boolean)
}

const totalFormations = (path) => path.sections.reduce((acc, s) => acc + s.formationIds.length, 0)

const coveredFormationsCount = computed(() => {
  const ids = new Set()
  learningPathsStore.learningPaths.forEach(p => p.sections.forEach(s => s.formationIds.forEach(id => ids.add(id))))
  return ids.size
})

// Accordéon
const openIds = ref(new Set())
const isOpen = (id) => openIds.value.has(id)
const toggleOpen = (id) => {
  const next = new Set(openIds.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  openIds.value = next
}
</script>
