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
              Create Learning Path
            </h1>
            <p class="hidden sm:block text-xs font-normal text-[#252A29]/60">
              Organize published formations into ordered sections, each with an ordered sequence
            </p>
          </div>
        </div>

        <button @click="$emit('navigate-back')" class="text-[#252A29]/70 hover:text-[#073F3B] px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-[#E7ECE8] hover:bg-[#F8F6F0] transition-all cursor-pointer">
          <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
          Back to Learning Paths
        </button>
      </header>

      <!-- Form Content -->
      <main class="p-6 sm:p-10 max-w-6xl w-full mx-auto space-y-6">

        <!-- STEP 1 - INFO -->
        <div class="bg-white p-6 sm:p-8 rounded-xl border border-[#E7ECE8] shadow-xs space-y-4">
          <div>
            <h2 class="text-sm font-bold text-[#073F3B] uppercase tracking-wider">1. Path Information</h2>
          </div>
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Path Name *</label>
              <input v-model="form.name" type="text" placeholder="e.g. Salesforce Consultant Onboarding" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
            <div>
              <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Description</label>
              <input v-model="form.description" type="text" placeholder="Short description of this path..." class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
            </div>
          </div>
        </div>

        <!-- STEP 2 - BUILD THE PATH (parcours à gauche, catalogue à droite) -->
        <div class="bg-white p-6 sm:p-8 rounded-xl border border-[#E7ECE8] shadow-xs space-y-4">
          <div>
            <h2 class="text-sm font-bold text-[#073F3B] uppercase tracking-wider">2. Build the Path</h2>
            <p class="text-xs text-[#252A29]/50 mt-1">Drag a formation from the right into a section on the left, or click it to add it to the last section.</p>
          </div>

          <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">

            <!-- GAUCHE : SECTIONS & SEQUENCE (comme Modules & Leçons) -->
            <div class="border border-[#E7ECE8] rounded-xl overflow-hidden">
              <div class="px-4 py-3 bg-[#F8F6F0] border-b border-[#E7ECE8]">
                <p class="text-[10px] font-bold text-[#073F3B] uppercase tracking-wider">
                  Path Sections ({{ form.sections.length }} · {{ totalFormationsInPath }} formation{{ totalFormationsInPath !== 1 ? 's' : '' }})
                </p>
                <p class="text-[10px] text-[#252A29]/50 mt-0.5">Drag section headers to reorder sections</p>
              </div>

              <div class="max-h-[28rem] overflow-y-auto">
                <div v-for="(section, si) in form.sections" :key="section.id" class="border-b border-[#E7ECE8] last:border-b-0">

                  <!-- Header Section (draggable pour réordonner les sections) -->
                  <div
                    draggable="true"
                    @dragstart="handleSectionDragStart(si)"
                    @dragover.prevent
                    @drop="handleSectionDrop(si)"
                    class="flex items-center gap-2 px-4 py-3 bg-[#F8F6F0]/60 cursor-grab active:cursor-grabbing"
                  >
                    <span class="text-[#252A29]/30">⠿</span>
                    <span class="w-6 h-6 rounded-md bg-[#073F3B] text-white text-[10px] font-bold flex items-center justify-center flex-shrink-0">{{ si + 1 }}</span>
                    <input
                      v-model="section.title"
                      type="text"
                      placeholder="Section title..."
                      class="flex-1 min-w-0 bg-transparent border-0 border-b border-dashed border-[#252A29]/30 focus:border-[#16756F] focus:outline-none text-xs font-semibold text-[#073F3B] py-0.5"
                    />
                    <span class="text-[10px] font-bold text-[#252A29]/40 flex-shrink-0">{{ section.formationIds.length }}</span>
                    <button type="button" @click="removeSection(si)" class="p-1 text-[#D9684A] cursor-pointer flex-shrink-0">
                      <svg class="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16"/></svg>
                    </button>
                  </div>

                  <!-- Zone de dépôt des formations de cette section -->
                  <div
                    @dragover.prevent
                    @drop="handleDropIntoSection(si, section.formationIds.length)"
                    class="px-4 py-3 space-y-2"
                  >
                    <div
                      v-if="section.formationIds.length === 0"
                      class="min-h-[3rem] flex items-center justify-center border-2 border-dashed border-[#16756F]/30 bg-[#16756F]/5 rounded-lg text-[10px] text-[#252A29]/40 italic px-2 text-center"
                    >
                      Drag a formation from the right, or click one.
                    </div>

                    <div
                      v-for="(f, fi) in sectionFormations(section)"
                      :key="f.id"
                      draggable="true"
                      @dragstart="handleItemDragStart(si, fi, f.id)"
                      @dragover.prevent
                      @drop.stop="handleDropIntoSection(si, fi)"
                      class="bg-[#F8F6F0] border border-[#E7ECE8] rounded-lg p-2.5 flex items-center gap-2 cursor-grab active:cursor-grabbing"
                    >
                      <span class="w-6 h-6 rounded-md bg-[#16756F] text-white text-[10px] font-bold flex items-center justify-center flex-shrink-0">
                        {{ si + 1 }}.{{ fi + 1 }}
                      </span>
                      <span class="text-[#252A29]/30">⠿</span>
                      <div class="flex-1 min-w-0">
                        <p class="text-xs font-semibold text-[#073F3B] truncate">{{ f.title }}</p>
                        <p class="text-[10px] text-[#252A29]/50">{{ f.category }} · {{ f.numberOfDays }} day(s)</p>
                      </div>
                      <button type="button" @click="removeFormationFromSection(si, f.id)" class="text-[#D9684A] font-bold text-sm hover:opacity-80 cursor-pointer flex-shrink-0">
                        &times;
                      </button>
                    </div>
                  </div>
                </div>
              </div>

              <div class="p-3 border-t border-[#E7ECE8]">
                <button type="button" @click="addSection"
                  class="flex items-center gap-2 text-xs font-bold text-[#073F3B] border border-dashed border-[#073F3B]/30 hover:border-[#073F3B] hover:bg-[#F8F6F0] rounded-lg px-4 py-2.5 transition-all cursor-pointer w-full justify-center">
                  + Add Section
                </button>
              </div>
            </div>

            <!-- DROITE : CATALOGUE DISPONIBLE -->
            <div class="border border-[#E7ECE8] rounded-xl overflow-hidden flex flex-col">
              <div class="px-4 py-3 bg-[#F8F6F0] border-b border-[#E7ECE8]">
                <p class="text-[10px] font-bold text-[#073F3B] uppercase tracking-wider">Available Formations (Published)</p>
              </div>

              <div class="p-3 border-b border-[#E7ECE8]">
                <input
                  v-model="searchQuery"
                  type="text"
                  placeholder="Search formation title..."
                  class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"
                />
              </div>

              <div class="max-h-[28rem] overflow-y-auto divide-y divide-[#E7ECE8]">
                <div v-if="availableFormations.length === 0" class="p-4 text-xs text-[#252A29]/40 italic">
                  No published formation matches your search, or all of them are already used in this path.
                </div>
                <div
                  v-for="f in availableFormations"
                  :key="f.id"
                  draggable="true"
                  @dragstart="handleCatalogDragStart(f.id)"
                  @click="addFormationByClick(f.id)"
                  class="p-3 flex items-center gap-2 cursor-grab active:cursor-grabbing hover:bg-[#F8F6F0] transition-colors"
                >
                  <span class="text-[#252A29]/30">⠿</span>
                  <div class="min-w-0">
                    <p class="text-xs font-semibold text-[#073F3B] truncate">{{ f.title }}</p>
                    <p class="text-[10px] text-[#252A29]/50">{{ f.category }} · {{ f.numberOfDays }} day(s)</p>
                  </div>
                </div>
              </div>
            </div>

          </div>
        </div>

        <!-- Actions -->
        <div class="flex items-center justify-end gap-3 pt-2 pb-8">
          <button type="button" @click="$emit('navigate-back')" class="px-6 py-3 text-xs font-semibold text-[#252A29]/60 hover:bg-[#F8F6F0] rounded-lg cursor-pointer">
            Cancel
          </button>
          <button
            type="button"
            @click="handleSubmit"
            :disabled="!canSubmit"
            :class="canSubmit ? 'bg-[#16756F] hover:bg-[#073F3B] cursor-pointer' : 'bg-[#16756F]/40 cursor-not-allowed'"
            class="text-white px-8 py-3 rounded-lg text-xs font-bold shadow-xs transition-all"
          >
            Create Learning Path
          </button>
        </div>

      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import Sidebar from '../components/Sidebar.vue'

const props = defineProps({
  currentView: { type: String, default: 'learning-path-form' },
  formations: { type: Array, required: true }
})

const emit = defineEmits(['navigate', 'navigate-back', 'create-learning-path'])

const isCollapsed = ref(false)
const isMobileMenuOpen = ref(false)

const form = ref({
  name: '',
  description: '',
  sections: [
    { id: Date.now(), title: 'Section 1', formationIds: [] }
  ]
})

const searchQuery = ref('')

const publishedFormations = computed(() => props.formations.filter(f => f.status === 'PUBLISHED'))

// Une formation ne peut être utilisée qu'une seule fois dans tout le parcours (toutes sections confondues)
const usedFormationIds = computed(() => form.value.sections.flatMap(s => s.formationIds))

const availableFormations = computed(() => {
  const query = searchQuery.value.toLowerCase().trim()
  return publishedFormations.value.filter(f =>
    !usedFormationIds.value.includes(f.id) &&
    (!query || f.title.toLowerCase().includes(query))
  )
})

const sectionFormations = (section) =>
  section.formationIds.map(id => props.formations.find(f => f.id === id)).filter(Boolean)

const totalFormationsInPath = computed(() => usedFormationIds.value.length)

const canSubmit = computed(() =>
  !!form.value.name.trim() &&
  form.value.sections.length > 0 &&
  form.value.sections.every(s => s.title.trim() && s.formationIds.length > 0)
)

// --- Sections ---
const addSection = () => {
  form.value.sections.push({ id: Date.now(), title: `Section ${form.value.sections.length + 1}`, formationIds: [] })
}
const removeSection = (si) => {
  form.value.sections.splice(si, 1)
}

const reorderSectionFromIndex = ref(null)
const handleSectionDragStart = (si) => {
  reorderSectionFromIndex.value = si
}
const handleSectionDrop = (toIdx) => {
  if (reorderSectionFromIndex.value === null || reorderSectionFromIndex.value === toIdx) return
  const sections = [...form.value.sections]
  const [moved] = sections.splice(reorderSectionFromIndex.value, 1)
  sections.splice(toIdx, 0, moved)
  form.value.sections = sections
  reorderSectionFromIndex.value = null
}

// --- Formations dans les sections (drag depuis le catalogue, ou déplacement/réordonnancement entre sections) ---
// draggedItem: { fromSectionIndex: null | number, formationId }
const draggedItem = ref(null)

const handleCatalogDragStart = (formationId) => {
  draggedItem.value = { fromSectionIndex: null, formationId }
}

const handleItemDragStart = (sectionIndex, itemIndex, formationId) => {
  draggedItem.value = { fromSectionIndex: sectionIndex, formationId }
}

const addFormationByClick = (formationId) => {
  if (form.value.sections.length === 0) addSection()
  const lastSection = form.value.sections[form.value.sections.length - 1]
  if (!lastSection.formationIds.includes(formationId)) {
    lastSection.formationIds.push(formationId)
  }
}

const handleDropIntoSection = (targetSectionIndex, targetItemIndex) => {
  if (!draggedItem.value) return
  const { fromSectionIndex, formationId } = draggedItem.value

  // Retire la formation de sa section d'origine si elle y était déjà
  if (fromSectionIndex !== null) {
    const fromSection = form.value.sections[fromSectionIndex]
    const idx = fromSection.formationIds.indexOf(formationId)
    if (idx !== -1) fromSection.formationIds.splice(idx, 1)
  }

  const targetSection = form.value.sections[targetSectionIndex]
  if (!targetSection.formationIds.includes(formationId)) {
    const insertAt = Math.min(targetItemIndex, targetSection.formationIds.length)
    targetSection.formationIds.splice(insertAt, 0, formationId)
  }

  draggedItem.value = null
}

const removeFormationFromSection = (sectionIndex, formationId) => {
  const section = form.value.sections[sectionIndex]
  section.formationIds = section.formationIds.filter(id => id !== formationId)
}

const handleSubmit = () => {
  if (!canSubmit.value) return

  emit('create-learning-path', {
    id: Date.now(),
    name: form.value.name,
    description: form.value.description,
    sections: form.value.sections.map(s => ({ id: s.id, title: s.title, formationIds: [...s.formationIds] }))
  })
  emit('navigate-back')
}
</script>