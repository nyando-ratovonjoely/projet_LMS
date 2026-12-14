<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import MainLayout from '../../layouts/MainLayout.vue'
import { showToast } from '../../components/Toast.vue'
import { getErrorMessage, getFieldErrors } from '../../services/api'
import { getTrainings } from '../../services/trainingService'
import { getReferences } from '../../services/referenceService'
import { createLearningPath, getLearningPath, updateLearningPath } from '../../services/learningPathService'

const route = useRoute()
const router = useRouter()

// Création ou modification ? (il y a un id dans l'adresse en modification)
const isEditMode = computed(() => !!route.params.id)

// ----- Données venant de l'API -----
const formations = ref([])
const pathStatuses = ref([])
const pathInfo = ref(null)   // en modification : { statusId, createdAt, updatedAt }

const errorMessage = ref('')
const fieldErrors = ref({})
const successMessage = ref('')
const saving = ref(false)

// ----- Formulaire -----
let nextKey = 1   // clé unique pour chaque section (sert à Vue pour les listes)

const newSection = (number) => ({ key: nextKey++, title: `Section ${number}`, trainingIds: [] })
const emptyForm = () => ({ name: '', description: '', sections: [newSection(1)] })

const form = ref(emptyForm())
const searchQuery = ref('')

// ----- Chargement -----
onMounted(async () => {
  try {
    formations.value = await getTrainings()
    const references = await getReferences()
    pathStatuses.value = references.learningPathStatuses
    if (isEditMode.value) {
      fillForm(await getLearningPath(route.params.id))
    } else {
      fillDemoPath()   // PRÉSENTATION : supprimer cette ligne après la soutenance
    }
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
})

// Remplit le formulaire avec un parcours existant (API → formulaire)
const fillForm = (path) => {
  const sections = []
  for (const section of path.sections) {
    sections.push({ key: nextKey++, title: section.title, trainingIds: [...section.trainingIds] })
  }
  form.value = { name: path.name, description: path.description || '', sections }
  pathInfo.value = { statusId: path.statusId, createdAt: path.createdAt, updatedAt: path.updatedAt }
}

// PRÉSENTATION : pré-remplit le parcours de démonstration.
// Les formations sont retrouvées par leur titre, parmi les formations publiées (aucun id écrit en dur).
const fillDemoPath = () => {
  const demoSection = (title, trainingTitle) => {
    const training = formations.value.find(f => f.title === trainingTitle && f.statusCode === 'PUBLISHED')
    return { key: nextKey++, title, trainingIds: training ? [training.id] : [] }
  }

  form.value = {
    name: 'Automation Specialist Path',
    description: 'Declarative automation first, then code: the path for consultants who automate business processes.',
    sections: [
      demoSection('Declarative Automation', 'Salesforce Administrator Essentials'),
      demoSection('Going Further with Code', 'Apex & Lightning Web Components')
    ]
  }
}

// Code du statut du parcours (DRAFT en création)
const statusCode = computed(() => {
  if (!pathInfo.value) return 'DRAFT'
  return pathStatuses.value.find(s => s.id === pathInfo.value.statusId)?.code ?? ''
})

const formatDate = (date) => new Date(date).toLocaleString()

// ----- Catalogue de droite -----

// Seules les formations publiées peuvent être ajoutées à un parcours
const publishedFormations = computed(() => formations.value.filter(f => f.statusCode === 'PUBLISHED'))

// Toutes les formations déjà utilisées dans le parcours (toutes sections confondues)
const usedTrainingIds = computed(() => {
  const ids = []
  for (const section of form.value.sections) {
    ids.push(...section.trainingIds)
  }
  return ids
})

// Publiées, pas encore utilisées, filtrées par la recherche
const availableFormations = computed(() => {
  const query = searchQuery.value.toLowerCase().trim()
  return publishedFormations.value.filter(f =>
    !usedTrainingIds.value.includes(f.id) &&
    (!query || f.title.toLowerCase().includes(query))
  )
})

// Formation à partir de son id
const formationById = (id) => formations.value.find(f => f.id === id)

// Formations d'une section, dans l'ordre
const sectionFormations = (section) => section.trainingIds.map(formationById).filter(Boolean)

const totalFormationsInPath = computed(() => usedTrainingIds.value.length)

// Bouton actif si : un nom, au moins une section, chaque section a un titre et une formation
const canSubmit = computed(() =>
  !!form.value.name.trim() &&
  form.value.sections.length > 0 &&
  form.value.sections.every(s => s.title.trim() && s.trainingIds.length > 0)
)

// ----- Sections -----
const addSection = () => {
  form.value.sections.push(newSection(form.value.sections.length + 1))
}
const removeSection = (si) => {
  form.value.sections.splice(si, 1)
}

// Réordonner les sections (glisser-déposer des en-têtes)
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

// ----- Formations dans les sections -----
// draggedItem : { fromSectionIndex: null (depuis le catalogue) ou numéro de section, trainingId }
const draggedItem = ref(null)

const handleCatalogDragStart = (trainingId) => {
  draggedItem.value = { fromSectionIndex: null, trainingId }
}

const handleItemDragStart = (sectionIndex, trainingId) => {
  draggedItem.value = { fromSectionIndex: sectionIndex, trainingId }
}

// Clic sur une formation du catalogue : ajout à la dernière section
const addFormationByClick = (trainingId) => {
  if (form.value.sections.length === 0) addSection()
  const lastSection = form.value.sections[form.value.sections.length - 1]
  if (!lastSection.trainingIds.includes(trainingId)) {
    lastSection.trainingIds.push(trainingId)
  }
}

// Dépôt dans une section, à une position donnée
const handleDropIntoSection = (targetSectionIndex, targetItemIndex) => {
  if (!draggedItem.value) return
  const { fromSectionIndex, trainingId } = draggedItem.value

  // Si la formation venait d'une section, on la retire de cette section
  if (fromSectionIndex !== null) {
    const fromSection = form.value.sections[fromSectionIndex]
    const idx = fromSection.trainingIds.indexOf(trainingId)
    if (idx !== -1) fromSection.trainingIds.splice(idx, 1)
  }

  // On l'insère dans la section cible, à la bonne position
  const targetSection = form.value.sections[targetSectionIndex]
  if (!targetSection.trainingIds.includes(trainingId)) {
    const insertAt = Math.min(targetItemIndex, targetSection.trainingIds.length)
    targetSection.trainingIds.splice(insertAt, 0, trainingId)
  }

  draggedItem.value = null
}

const removeFormationFromSection = (sectionIndex, trainingId) => {
  const section = form.value.sections[sectionIndex]
  section.trainingIds = section.trainingIds.filter(id => id !== trainingId)
}

// ----- Enregistrement -----

// Transforme le formulaire en données attendues par l'API (LearningPathRequest)
const buildRequest = () => ({
  name: form.value.name,
  description: form.value.description || null,
  sections: form.value.sections.map(s => ({ title: s.title, trainingIds: [...s.trainingIds] }))
})

const handleSubmit = async () => {
  if (!canSubmit.value) return
  errorMessage.value = ''
  fieldErrors.value = {}
  successMessage.value = ''
  saving.value = true
  try {
    if (isEditMode.value) {
      // Modification : retour à la liste des parcours
      await updateLearningPath(route.params.id, buildRequest())
      showToast('Learning path saved.')
      router.push('/learning-paths')
      return
    }
    const id = await createLearningPath(buildRequest())
    showToast(`Learning path created as DRAFT (id ${id}).`)
    form.value = emptyForm()
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
    fieldErrors.value = getFieldErrors(error)
  } finally {
    saving.value = false
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
}
</script>

<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <!-- Top Bar -->
    <header class="bg-gradient-to-r from-white via-white to-cream border-b border-mist sticky top-0 z-10 shadow-xs">
      <div class="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 min-h-[4.5rem] py-3 flex flex-wrap items-center justify-between gap-x-4 gap-y-3">
      <div class="flex items-center gap-4">
        <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink hover:bg-cream">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>

        <!-- Icône de la section (même icône que dans le menu) -->
        <div class="hidden sm:flex text-primary flex-shrink-0">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 20l-5.447-2.724A1 1 0 013 16.382V5.618a1 1 0 011.447-.894L9 7m0 13l6-3m-6 3V7m6 10l4.553 2.276A1 1 0 0021 18.382V7.618a1 1 0 00-.553-.894L15 4m0 13V4m0 0L9 7"/></svg>
        </div>
        <div class="space-y-0.5">
          <h1 class="text-xl font-bold tracking-tight text-ink leading-tight">
            {{ isEditMode ? 'Edit learning path' : 'Add learning path' }}
          </h1>
          <p v-if="pathInfo" class="hidden sm:block text-xs font-normal text-ink/50">
            {{ statusCode }} · Created {{ formatDate(pathInfo.createdAt) }} · Last updated {{ formatDate(pathInfo.updatedAt) }}
          </p>
          <p v-else class="hidden sm:block text-xs font-normal text-ink/50">
            Organize published trainings into ordered sections, each with an ordered sequence
          </p>
        </div>
      </div>

      <RouterLink to="/learning-paths" class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-colors cursor-pointer">
        <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
        Back to learning paths
      </RouterLink>
      </div>
    </header>

    <!-- Form Content -->
    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-6">

      <!-- Messages -->
      <div v-if="errorMessage" class="sticky top-[calc(4.5rem+1px)] z-[5] bg-white border border-coral/40 border-l-4 border-l-coral text-coral shadow-sm text-xs font-semibold rounded-lg p-4">
        <p>{{ errorMessage }}</p>
        <ul v-if="Object.keys(fieldErrors).length > 0" class="mt-2 list-disc pl-5 font-normal space-y-0.5">
          <template v-for="(message, field) in fieldErrors" :key="field"><li v-if="!['name', 'description'].includes(field)">{{ message }}</li></template>
        </ul>
      </div>

      <!-- Parcours archivé : la modification le repassera en brouillon -->
      <div v-if="statusCode === 'ARCHIVED'" class="bg-gold/10 border border-gold/30 text-gold-dark text-xs font-semibold rounded-lg p-4">
        This learning path is archived. Saving your changes will move it back to DRAFT.
      </div>

      <!-- ÉTAPE 1 : INFORMATIONS -->
      <div class="bg-white p-6 sm:p-8 rounded-lg border border-mist shadow-xs space-y-4">
        <div>
          <h2 class="text-sm font-semibold text-primary-dark">1. Path information</h2>
        </div>
        <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label class="block text-xs font-semibold text-primary-dark mb-1">Path name <span class="text-coral">*</span></label>
            <input v-model="form.name" type="text" placeholder="e.g. Salesforce Consultant Onboarding" class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
            <p v-if="fieldErrors.name" class="text-[11px] text-coral mt-1">{{ fieldErrors.name }}</p>
          </div>
          <div>
            <label class="block text-xs font-semibold text-primary-dark mb-1">Description</label>
            <input v-model="form.description" type="text" placeholder="Short description of this path..." class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
            <p v-if="fieldErrors.description" class="text-[11px] text-coral mt-1">{{ fieldErrors.description }}</p>
          </div>
        </div>
      </div>

      <!-- ÉTAPE 2 : CONSTRUIRE LE PARCOURS -->
      <div class="bg-white p-6 sm:p-8 rounded-lg border border-mist shadow-xs space-y-4">
        <div>
          <h2 class="text-sm font-semibold text-primary-dark">2. Build the path</h2>
          <p class="text-xs text-ink/50 mt-1">Drag a training from the right into a section on the left, or click it to add it to the last section.</p>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">

          <!-- GAUCHE : SECTIONS ET ORDRE -->
          <div class="border border-mist rounded-lg overflow-hidden">
            <div class="px-4 py-3 bg-cream border-b border-mist">
              <p class="text-xs font-semibold text-primary-dark">
                Path sections ({{ form.sections.length }} · {{ totalFormationsInPath }} {{ totalFormationsInPath === 1 ? 'training' : 'trainings' }})
              </p>
              <p class="text-[11px] text-ink/50 mt-0.5">Drag section headers to reorder sections</p>
            </div>

            <div class="max-h-[28rem] overflow-y-auto">
              <div v-for="(section, si) in form.sections" :key="section.key" class="border-b border-mist last:border-b-0">

                <!-- En-tête de section (glisser pour réordonner) -->
                <div
                  draggable="true"
                  @dragstart="handleSectionDragStart(si)"
                  @dragover.prevent
                  @drop="handleSectionDrop(si)"
                  class="flex items-center gap-2 px-4 py-3 bg-cream/60 cursor-grab active:cursor-grabbing"
                >
                  <span class="text-ink/30">⠿</span>
                  <span class="w-6 h-6 rounded-md bg-primary-dark text-white text-[11px] font-bold flex items-center justify-center flex-shrink-0">{{ si + 1 }}</span>
                  <input
                    v-model="section.title"
                    type="text"
                    placeholder="Section title..."
                    class="flex-1 min-w-0 bg-transparent border-0 border-b border-dashed border-ink/30 focus:border-primary focus:outline-none text-xs font-semibold text-primary-dark py-0.5"
                  />
                  <span class="text-[11px] font-bold text-ink/40 flex-shrink-0">{{ section.trainingIds.length }}</span>
                  <button type="button" @click="removeSection(si)" class="p-1 text-coral cursor-pointer flex-shrink-0">
                    <svg class="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16"/></svg>
                  </button>
                </div>

                <!-- Zone de dépôt des formations de la section -->
                <div
                  @dragover.prevent
                  @drop="handleDropIntoSection(si, section.trainingIds.length)"
                  class="px-4 py-3 space-y-2"
                >
                  <div
                    v-if="section.trainingIds.length === 0"
                    class="min-h-[3rem] flex items-center justify-center border-2 border-dashed border-primary/30 bg-primary/5 rounded-lg text-[11px] text-ink/40 italic px-2 text-center"
                  >
                    Drag a training from the right, or click one.
                  </div>

                  <div
                    v-for="(f, fi) in sectionFormations(section)"
                    :key="f.id"
                    draggable="true"
                    @dragstart="handleItemDragStart(si, f.id)"
                    @dragover.prevent
                    @drop.stop="handleDropIntoSection(si, fi)"
                    class="bg-cream border border-mist rounded-lg p-2.5 flex items-center gap-2 cursor-grab active:cursor-grabbing"
                  >
                    <span class="w-6 h-6 rounded-md bg-primary text-white text-[11px] font-bold flex items-center justify-center flex-shrink-0">
                      {{ si + 1 }}.{{ fi + 1 }}
                    </span>
                    <span class="text-ink/30">⠿</span>
                    <div class="flex-1 min-w-0">
                      <p class="text-xs font-semibold text-primary-dark truncate" :title="f.title">{{ f.title }}</p>
                      <p class="text-[11px] text-ink/50">
                        {{ f.categoryLabel }} · {{ f.numberOfDays }} {{ f.numberOfDays === 1 ? 'day' : 'days' }}
                        <!-- Formation qui n'est plus publiée : à retirer pour pouvoir enregistrer -->
                        <span v-if="f.statusCode !== 'PUBLISHED'" class="text-coral font-semibold">· {{ f.statusCode }} (remove it to save)</span>
                      </p>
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
                class="flex items-center gap-2 text-xs font-bold text-primary-dark border border-dashed border-primary-dark/30 hover:border-primary-dark hover:bg-cream rounded-lg px-4 py-2.5 transition-colors cursor-pointer w-full justify-center">
                + Add section
              </button>
            </div>
          </div>

          <!-- DROITE : FORMATIONS PUBLIÉES DISPONIBLES -->
          <div class="border border-mist rounded-lg overflow-hidden flex flex-col">
            <div class="px-4 py-3 bg-cream border-b border-mist">
              <p class="text-xs font-semibold text-primary-dark">Available trainings (Published)</p>
            </div>

            <div class="p-3 border-b border-mist">
              <input
                v-model="searchQuery"
                type="text"
                placeholder="Search training title..."
                class="w-full border border-mist rounded-md p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"
              />
            </div>

            <div class="max-h-[28rem] overflow-y-auto divide-y divide-mist">
              <div v-if="availableFormations.length === 0" class="p-4 text-xs text-ink/40 italic">
                No published training matches your search, or all of them are already used in this path.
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
                  <p class="text-xs font-semibold text-primary-dark truncate" :title="f.title">{{ f.title }}</p>
                  <p class="text-[11px] text-ink/50">{{ f.categoryLabel }} · {{ f.numberOfDays }} {{ f.numberOfDays === 1 ? 'day' : 'days' }}</p>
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
          :disabled="!canSubmit || saving"
          :class="canSubmit && !saving ? 'bg-primary hover:bg-primary-dark cursor-pointer' : 'bg-primary/40 cursor-not-allowed'"
          class="text-white px-8 py-3 rounded-lg text-xs font-bold shadow-xs transition-colors"
        >
          {{ saving ? 'Saving...' : 'Save' }}
        </button>
      </div>

    </main>
  </MainLayout>
</template>