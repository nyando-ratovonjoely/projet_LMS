<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import MainLayout from '../../layouts/MainLayout.vue'
import { useFormationsStore } from '../../stores/formations'
import { useLearningPathsStore } from '../../stores/learningPaths'

const router = useRouter()
const formationsStore = useFormationsStore()
const learningPathsStore = useLearningPathsStore()

const form = ref({
  name: '',
  description: '',
  sections: [
    { id: Date.now(), title: 'Section 1', formationIds: [] }
  ]
})

const searchQuery = ref('')

const publishedFormations = computed(() => formationsStore.formations.filter(f => f.status === 'PUBLISHED'))

// A formation can only be used once across the whole path (across all sections)
const usedFormationIds = computed(() => form.value.sections.flatMap(s => s.formationIds))

const availableFormations = computed(() => {
  const query = searchQuery.value.toLowerCase().trim()
  return publishedFormations.value.filter(f =>
    !usedFormationIds.value.includes(f.id) &&
    (!query || f.title.toLowerCase().includes(query))
  )
})

const sectionFormations = (section) =>
  section.formationIds.map(id => formationsStore.getFormationById(id)).filter(Boolean)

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

// --- Formations within sections (drag from the catalog, or move/reorder between sections) ---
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

  // Remove the formation from its original section if it was already there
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

  learningPathsStore.createLearningPath({
    id: Date.now(),
    name: form.value.name,
    description: form.value.description,
    sections: form.value.sections.map(s => ({ id: s.id, title: s.title, formationIds: [...s.formationIds] }))
  })
  router.push('/learning-paths')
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
            Create Learning Path
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/60">
            Organize published formations into ordered sections, each with an ordered sequence
          </p>
        </div>
      </div>

      <RouterLink to="/learning-paths" class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-all cursor-pointer">
        <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
        Back to Learning Paths
      </RouterLink>
    </header>

    <!-- Form Content -->
    <main class="p-6 sm:p-10 max-w-6xl w-full mx-auto space-y-6">

      <!-- STEP 1 - INFO -->
      <div class="bg-white p-6 sm:p-8 rounded-xl border border-mist shadow-xs space-y-4">
        <div>
          <h2 class="text-sm font-bold text-primary-dark uppercase tracking-wider">1. Path Information</h2>
        </div>
        <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label class="block text-xs font-bold text-primary-dark uppercase tracking-wider mb-1">Path Name *</label>
            <input v-model="form.name" type="text" placeholder="e.g. Salesforce Consultant Onboarding" class="w-full border border-mist rounded-lg p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
          </div>
          <div>
            <label class="block text-xs font-bold text-primary-dark uppercase tracking-wider mb-1">Description</label>
            <input v-model="form.description" type="text" placeholder="Short description of this path..." class="w-full border border-mist rounded-lg p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
          </div>
        </div>
      </div>

      <!-- STEP 2 - BUILD THE PATH (path on the left, catalog on the right) -->
      <div class="bg-white p-6 sm:p-8 rounded-xl border border-mist shadow-xs space-y-4">
        <div>
          <h2 class="text-sm font-bold text-primary-dark uppercase tracking-wider">2. Build the Path</h2>
          <p class="text-xs text-ink/50 mt-1">Drag a formation from the right into a section on the left, or click it to add it to the last section.</p>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">

          <!-- LEFT: SECTIONS & SEQUENCE (like Modules & Lessons) -->
          <div class="border border-mist rounded-xl overflow-hidden">
            <div class="px-4 py-3 bg-cream border-b border-mist">
              <p class="text-[10px] font-bold text-primary-dark uppercase tracking-wider">
                Path Sections ({{ form.sections.length }} · {{ totalFormationsInPath }} formation{{ totalFormationsInPath !== 1 ? 's' : '' }})
              </p>
              <p class="text-[10px] text-ink/50 mt-0.5">Drag section headers to reorder sections</p>
            </div>

            <div class="max-h-[28rem] overflow-y-auto">
              <div v-for="(section, si) in form.sections" :key="section.id" class="border-b border-mist last:border-b-0">

                <!-- Section Header (draggable to reorder sections) -->
                <div
                  draggable="true"
                  @dragstart="handleSectionDragStart(si)"
                  @dragover.prevent
                  @drop="handleSectionDrop(si)"
                  class="flex items-center gap-2 px-4 py-3 bg-cream/60 cursor-grab active:cursor-grabbing"
                >
                  <span class="text-ink/30">⠿</span>
                  <span class="w-6 h-6 rounded-md bg-primary-dark text-white text-[10px] font-bold flex items-center justify-center flex-shrink-0">{{ si + 1 }}</span>
                  <input
                    v-model="section.title"
                    type="text"
                    placeholder="Section title..."
                    class="flex-1 min-w-0 bg-transparent border-0 border-b border-dashed border-ink/30 focus:border-primary focus:outline-none text-xs font-semibold text-primary-dark py-0.5"
                  />
                  <span class="text-[10px] font-bold text-ink/40 flex-shrink-0">{{ section.formationIds.length }}</span>
                  <button type="button" @click="removeSection(si)" class="p-1 text-coral cursor-pointer flex-shrink-0">
                    <svg class="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16"/></svg>
                  </button>
                </div>

                <!-- Drop zone for this section's formations -->
                <div
                  @dragover.prevent
                  @drop="handleDropIntoSection(si, section.formationIds.length)"
                  class="px-4 py-3 space-y-2"
                >
                  <div
                    v-if="section.formationIds.length === 0"
                    class="min-h-[3rem] flex items-center justify-center border-2 border-dashed border-primary/30 bg-primary/5 rounded-lg text-[10px] text-ink/40 italic px-2 text-center"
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
                    class="bg-cream border border-mist rounded-lg p-2.5 flex items-center gap-2 cursor-grab active:cursor-grabbing"
                  >
                    <span class="w-6 h-6 rounded-md bg-primary text-white text-[10px] font-bold flex items-center justify-center flex-shrink-0">
                      {{ si + 1 }}.{{ fi + 1 }}
                    </span>
                    <span class="text-ink/30">⠿</span>
                    <div class="flex-1 min-w-0">
                      <p class="text-xs font-semibold text-primary-dark truncate">{{ f.title }}</p>
                      <p class="text-[10px] text-ink/50">{{ f.category }} · {{ f.numberOfDays }} day(s)</p>
                    </div>
                    <button type="button" @click="removeFormationFromSection(si, f.id)" class="text-coral font-bold text-sm hover:opacity-80 cursor-pointer flex-shrink-0">
                      &times;
                    </button>
                  </div>
                </div>
              </div>
            </div>

            <div class="p-3 border-t border-mist">
              <button type="button" @click="addSection"
                class="flex items-center gap-2 text-xs font-bold text-primary-dark border border-dashed border-primary-dark/30 hover:border-primary-dark hover:bg-cream rounded-lg px-4 py-2.5 transition-all cursor-pointer w-full justify-center">
                + Add Section
              </button>
            </div>
          </div>

          <!-- DROITE : CATALOGUE DISPONIBLE -->
          <div class="border border-mist rounded-xl overflow-hidden flex flex-col">
            <div class="px-4 py-3 bg-cream border-b border-mist">
              <p class="text-[10px] font-bold text-primary-dark uppercase tracking-wider">Available Formations (Published)</p>
            </div>

            <div class="p-3 border-b border-mist">
              <input
                v-model="searchQuery"
                type="text"
                placeholder="Search formation title..."
                class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"
              />
            </div>

            <div class="max-h-[28rem] overflow-y-auto divide-y divide-mist">
              <div v-if="availableFormations.length === 0" class="p-4 text-xs text-ink/40 italic">
                No published formation matches your search, or all of them are already used in this path.
              </div>
              <div
                v-for="f in availableFormations"
                :key="f.id"
                draggable="true"
                @dragstart="handleCatalogDragStart(f.id)"
                @click="addFormationByClick(f.id)"
                class="p-3 flex items-center gap-2 cursor-grab active:cursor-grabbing hover:bg-cream transition-colors"
              >
                <span class="text-ink/30">⠿</span>
                <div class="min-w-0">
                  <p class="text-xs font-semibold text-primary-dark truncate">{{ f.title }}</p>
                  <p class="text-[10px] text-ink/50">{{ f.category }} · {{ f.numberOfDays }} day(s)</p>
                </div>
              </div>
            </div>
          </div>

        </div>
      </div>

      <!-- Actions -->
      <div class="flex items-center justify-end gap-3 pt-2 pb-8">
        <RouterLink to="/learning-paths" class="px-6 py-3 text-xs font-semibold text-ink/60 hover:bg-cream rounded-lg cursor-pointer">
          Cancel
        </RouterLink>
        <button
          type="button"
          @click="handleSubmit"
          :disabled="!canSubmit"
          :class="canSubmit ? 'bg-primary hover:bg-primary-dark cursor-pointer' : 'bg-primary/40 cursor-not-allowed'"
          class="text-white px-8 py-3 rounded-lg text-xs font-bold shadow-xs transition-all"
        >
          Create Learning Path
        </button>
      </div>

    </main>
  </MainLayout>
</template>
