<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import MainLayout from '../../layouts/MainLayout.vue'
import { showToast } from '../../components/Toast.vue'
import { getErrorMessage, getFieldErrors } from '../../services/api'
import { getReferences, getCompetencies } from '../../services/referenceService'
import { getTraining, createTraining, updateTraining } from '../../services/trainingService'
import { uploadPdf, fileLink } from '../../services/fileService'

const route = useRoute()
const router = useRouter()

// Création ou modification ? (il y a un id dans l'adresse en modification)
const isEditMode = computed(() => !!route.params.id)

// ----- Sections ouvertes / fermées -----
const step1Open = ref(true)
// Étapes 2 et 3 : fermées en création, ouvertes en modification
const step2Open = ref(isEditMode.value)
const step3Open = ref(isEditMode.value)

// ----- Listes venant de la base -----
const refs = ref({
  trainingCategories: [], deliveryModes: [], trainingLevels: [], trainerTypes: [], trainingStatuses: [],
  targetRoles: [], competencyLevels: [], lessonTypes: [], attachmentTypes: []
})
const competences = ref([])

// ----- Formulaire -----
const emptyForm = () => ({
  title: '',
  categoryId: null,
  numberOfDays: '',
  deliveryModeId: null,
  levelId: null,
  providerTypeId: null,
  maxParticipants: '',
  targetRoleIds: [],
  description: '',
  outline: '',
  outcomes: '',
  competencies: [],   // { competencyId, competencyLevelId }
  modules: []         // { key, title, lessons: [...] }
})

const form = ref(emptyForm())
const errorMessage = ref('')
const fieldErrors = ref({})
const saving = ref(false)

// Informations de la formation modifiée, affichées en haut (statut, dates)
const trainingInfo = ref(null)   // { statusId, createdAt, updatedAt }

// Clé unique pour chaque module / leçon (sert à Vue pour les listes)
let nextKey = 1

// Id d'une valeur de référence à partir de son code (ex : 'THEORY')
const idOf = (list, code) => list.find(item => item.code === code)?.id ?? null

// ----- Chargement -----
onMounted(async () => {
  try {
    refs.value = await getReferences()
    competences.value = await getCompetencies()
    if (isEditMode.value) {
      const training = await getTraining(route.params.id)
      fillForm(training)
    } else {
      form.value.providerTypeId = idOf(refs.value.trainerTypes, 'INTERNAL')
      fillDemoTraining()   // PRÉSENTATION : supprimer cette ligne après la soutenance
    }
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  }
})

// Remplit le formulaire avec une formation existante (API → formulaire)
const fillForm = (training) => {
  const competencies = []
  for (const c of training.competencies) {
    competencies.push({ competencyId: c.competencyId, competencyLevelId: c.competencyLevelId })
  }

  const modules = []
  for (const m of training.modules) {
    const lessons = []
    for (const l of m.lessons) {
      const attachments = []
      for (const a of l.attachments) {
        attachments.push({
          attachmentTypeId: a.attachmentTypeId,
          name: a.name,
          fileExtension: a.fileExtension,
          externalLink: a.externalLink,
          fileUrl: a.fileUrl   // adresse du PDF importé : gardée à la modification
        })
      }
      lessons.push({
        key: nextKey++,
        title: l.title,
        lessonTypeId: l.lessonTypeId,
        durationMinutes: l.durationMinutes,
        expanded: false,
        newExternalLink: '',
        attachments
      })
    }
    modules.push({ key: nextKey++, title: m.title, lessons })
  }

  form.value = {
    title: training.title,
    categoryId: training.categoryId,
    numberOfDays: training.numberOfDays,
    deliveryModeId: training.deliveryModeId,
    levelId: training.levelId,
    providerTypeId: training.providerTypeId,
    maxParticipants: training.maxParticipants ?? '',
    targetRoleIds: [...training.targetRoleIds],
    description: training.description || '',
    outline: training.outline || '',
    outcomes: training.outcomes || '',
    competencies,
    modules
  }

  trainingInfo.value = {
    statusId: training.statusId,
    createdAt: training.createdAt,
    updatedAt: training.updatedAt
  }
}

// PRÉSENTATION : pré-remplit le formulaire de création avec une formation de démonstration.
// Toutes les références sont retrouvées par leur code (ou leur nom) : aucun id écrit en dur.
// Le PDF de la dernière leçon n'est pas pré-rempli : il est importé à la main pendant la démo.
const competencyIdByName = (name) => competences.value.find(c => c.name === name)?.id ?? null

const demoLesson = (title, typeCode, minutes, link) => {
  const attachments = []
  if (link) {
    attachments.push({
      attachmentTypeId: idOf(refs.value.attachmentTypes, 'LINK'),
      name: link,
      fileExtension: null,
      externalLink: link,
      fileUrl: null
    })
  }
  return {
    key: nextKey++,
    title,
    lessonTypeId: idOf(refs.value.lessonTypes, typeCode),
    durationMinutes: minutes,
    expanded: false,
    newExternalLink: '',
    attachments
  }
}

const fillDemoTraining = () => {
  const roleIds = []
  for (const code of ['G0', 'G1']) {
    const id = idOf(refs.value.targetRoles, code)
    if (id !== null) roleIds.push(id)
  }

  form.value = {
    title: 'Salesforce Flow Automation',
    categoryId: idOf(refs.value.trainingCategories, 'TECHNICAL'),
    numberOfDays: 1,
    deliveryModeId: idOf(refs.value.deliveryModes, 'FACE_TO_FACE'),
    levelId: idOf(refs.value.trainingLevels, 'BEGINNER'),
    providerTypeId: idOf(refs.value.trainerTypes, 'EXTERNAL'),
    maxParticipants: 18,
    targetRoleIds: roleIds,
    description: 'Automate business processes in Salesforce with Flow Builder, without writing code.',
    outline: 'One day to automate the most common business processes with Flow.\n'
      + '• Flow Builder and flow types\n'
      + '• Screen flows\n'
      + '• Record-triggered flows\n'
      + '• Best practices and debugging',
    outcomes: 'Build screen and record-triggered flows and apply Flow best practices.',
    competencies: [
      { competencyId: competencyIdByName('Technical Expertise'), competencyLevelId: idOf(refs.value.competencyLevels, 'INTERMEDIATE') },
      { competencyId: competencyIdByName('Business Acumen'), competencyLevelId: idOf(refs.value.competencyLevels, 'BASIC') }
    ],
    modules: [
      {
        key: nextKey++,
        title: 'Flow Basics',
        lessons: [
          demoLesson('Introduction to Flow Builder', 'THEORY', 60,
            'https://trailhead.salesforce.com/content/learn/trails/build-flows-with-flow-builder'),
          demoLesson('Building a Screen Flow', 'PRACTICE', 90,
            'https://trailhead.salesforce.com/content/learn/modules/screen-flows')
        ]
      },
      {
        key: nextKey++,
        title: 'Automation in Practice',
        lessons: [
          demoLesson('Record-Triggered Flows', 'THEORY', 60,
            'https://trailhead.salesforce.com/content/learn/modules/record-triggered-flows'),
          demoLesson('Best Practices and Debugging', 'CASE_STUDY', 60, null)   // PDF importé à la main
        ]
      }
    ]
  }
}

// ----- Affichage en haut : statut et dates -----

// Code du statut (DRAFT par défaut en création)
const statusCode = computed(() => {
  if (!trainingInfo.value) return 'DRAFT'
  const status = refs.value.trainingStatuses.find(s => s.id === trainingInfo.value.statusId)
  return status ? status.code : ''
})

// Date lisible, dans le fuseau de l'utilisateur
const formatDate = (date) => new Date(date).toLocaleString()

// ----- Public cible (glisser-déposer ou clic) -----
const selectedRoles = computed(() =>
  refs.value.targetRoles.filter(r => form.value.targetRoleIds.includes(r.id))
)
const availableRoles = computed(() =>
  refs.value.targetRoles.filter(r => !form.value.targetRoleIds.includes(r.id))
)

const draggedRoleId = ref(null)
const handleDragStart = (roleId) => { draggedRoleId.value = roleId }
const handleDropSelected = () => {
  if (draggedRoleId.value !== null) selectTargetRole(draggedRoleId.value)
  draggedRoleId.value = null
}
const selectTargetRole = (roleId) => {
  if (!form.value.targetRoleIds.includes(roleId)) form.value.targetRoleIds.push(roleId)
}
const removeTargetRole = (roleId) => {
  form.value.targetRoleIds = form.value.targetRoleIds.filter(id => id !== roleId)
}

// ----- Compétences -----
const addCompetency = () => form.value.competencies.push({ competencyId: null, competencyLevelId: null })
const removeCompetency = (index) => form.value.competencies.splice(index, 1)

// ----- Modules et leçons -----
const totalLessons = computed(() => {
  let total = 0
  for (const mod of form.value.modules) total += mod.lessons.length
  return total
})

const addModule = () => form.value.modules.push({ key: nextKey++, title: '', lessons: [] })
const removeModule = (index) => form.value.modules.splice(index, 1)

const addLesson = (mod) => {
  mod.lessons.push({
    key: nextKey++,
    title: '',
    lessonTypeId: idOf(refs.value.lessonTypes, 'THEORY'),
    durationMinutes: 30,
    expanded: true,
    newExternalLink: '',
    attachments: []   // { attachmentTypeId, name, fileExtension, externalLink, fileUrl }
  })
}
const removeLesson = (mod, index) => mod.lessons.splice(index, 1)

// ----- Pièces jointes : PDF importés et liens externes -----

// Leçon dont le PDF est en cours d'envoi (pour afficher "Uploading...")
const uploadingKey = ref(null)

// Fichier : le PDF est envoyé tout de suite au module d'import, qui renvoie son adresse
const handleFileSelect = async (event, lesson) => {
  const file = event.target.files[0]
  event.target.value = ''   // permet de choisir à nouveau le même fichier
  if (!file) return

  errorMessage.value = ''
  uploadingKey.value = lesson.key
  try {
    const uploaded = await uploadPdf(file)
    lesson.attachments.push({
      attachmentTypeId: idOf(refs.value.attachmentTypes, 'FILE'),
      name: uploaded.name,
      fileExtension: uploaded.fileExtension,
      externalLink: null,
      fileUrl: uploaded.fileUrl
    })
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  } finally {
    uploadingKey.value = null
  }
}

// Lien externe
const addExternalLink = (lesson) => {
  const link = lesson.newExternalLink.trim()
  if (link) {
    lesson.attachments.push({
      attachmentTypeId: idOf(refs.value.attachmentTypes, 'LINK'),
      name: link,
      fileExtension: null,
      externalLink: link,
      fileUrl: null
    })
    lesson.newExternalLink = ''
  }
}

const removeAttachment = (lesson, index) => lesson.attachments.splice(index, 1)

// ----- Enregistrement -----

// Nombre ou null si le champ est vide
const toNumber = (value) => (value === '' || value === null ? null : Number(value))

// Transforme le formulaire en données attendues par l'API (TrainingRequest)
const buildRequest = () => {
  const modules = []
  for (const mod of form.value.modules) {
    const lessons = []
    for (const lesson of mod.lessons) {
      lessons.push({
        title: lesson.title,
        lessonTypeId: lesson.lessonTypeId,
        durationMinutes: toNumber(lesson.durationMinutes),
        attachments: lesson.attachments
      })
    }
    modules.push({ title: mod.title, lessons })
  }

  return {
    title: form.value.title,
    description: form.value.description || null,
    categoryId: form.value.categoryId,
    numberOfDays: toNumber(form.value.numberOfDays),
    deliveryModeId: form.value.deliveryModeId,
    levelId: form.value.levelId,
    providerTypeId: form.value.providerTypeId,
    maxParticipants: toNumber(form.value.maxParticipants),
    outline: form.value.outline || null,
    outcomes: form.value.outcomes || null,
    targetRoleIds: form.value.targetRoleIds,
    competencies: form.value.competencies,
    modules
  }
}

// Création ou modification, puis retour au catalogue
const handleSubmit = async () => {
  errorMessage.value = ''
  fieldErrors.value = {}
  saving.value = true
  try {
    if (isEditMode.value) {
      await updateTraining(route.params.id, buildRequest())
    } else {
      await createTraining(buildRequest())
    }
    showToast('Training saved.')
    router.push('/formations')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
    fieldErrors.value = getFieldErrors(error)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <!-- Top Bar -->
    <header class="bg-gradient-to-r from-white via-white to-cream border-b border-mist sticky top-0 z-10 shadow-xs">
      <div class="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 min-h-[4.5rem] py-3 flex flex-wrap items-center justify-between gap-x-4 gap-y-3">
      <div class="flex items-center gap-4">
        <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink/70 hover:bg-cream focus:outline-none transition-colors">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>
        <!-- Icône de la section (même icône que dans le menu) -->
        <div class="hidden sm:flex text-primary flex-shrink-0">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253"/></svg>
        </div>
        <div class="space-y-0.5">
          <h1 class="text-xl font-bold tracking-tight text-ink leading-tight">
            {{ isEditMode ? 'Edit training' : 'Add training' }}
          </h1>
          <!-- En modification : dates de création et de dernière modification -->
          <p v-if="trainingInfo" class="hidden sm:block text-xs font-normal text-ink/50">
            Created {{ formatDate(trainingInfo.createdAt) }} · Last updated {{ formatDate(trainingInfo.updatedAt) }}
          </p>
          <p v-else class="hidden sm:block text-xs font-normal text-ink/50">
            Define course metadata, attach lesson documents, type, duration and structure modules
          </p>
        </div>
      </div>

      <div class="flex items-center gap-3">
        <!-- Statut réel de la formation (DRAFT en création) -->
        <span
          :class="{
            'bg-primary/10 border-primary/30 text-primary': statusCode === 'PUBLISHED',
            'bg-gold/15 border-gold/30 text-gold-dark': statusCode === 'DRAFT',
            'bg-coral/10 border-coral/30 text-coral': statusCode === 'ARCHIVED'
          }"
          class="hidden sm:inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border text-xs font-bold"
        >
          <span
            :class="{
              'bg-primary': statusCode === 'PUBLISHED',
              'bg-gold': statusCode === 'DRAFT',
              'bg-coral': statusCode === 'ARCHIVED'
            }"
            class="w-1.5 h-1.5 rounded-full"
          ></span>
          {{ statusCode }}
        </span>
        <RouterLink to="/formations" class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-colors cursor-pointer">
          <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
          Back
        </RouterLink>
      </div>
      </div>
    </header>

    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-6">

      <!-- Messages -->
      <div v-if="errorMessage" class="sticky top-[calc(4.5rem+1px)] z-[5] bg-white border border-coral/40 border-l-4 border-l-coral text-coral shadow-sm text-xs font-semibold rounded-lg p-4">
        <p>{{ errorMessage }}</p>
        <ul v-if="Object.keys(fieldErrors).length > 0" class="mt-2 list-disc pl-5 font-normal space-y-0.5">
          <template v-for="(message, field) in fieldErrors" :key="field"><li v-if="!['title', 'categoryId', 'numberOfDays', 'deliveryModeId', 'levelId', 'providerTypeId', 'maxParticipants', 'description', 'outline', 'outcomes'].includes(field)">{{ message }}</li></template>
        </ul>
      </div>

      <!-- Formation archivée : la modification la repassera en brouillon -->
      <div v-if="statusCode === 'ARCHIVED'" class="bg-gold/10 border border-gold/30 text-gold-dark text-xs font-semibold rounded-lg p-4">
        This training is archived. Saving your changes will move it back to DRAFT.
      </div>

      <!-- SECTION 1 — BASIC INFORMATION -->
      <div class="bg-white rounded-lg border border-mist shadow-xs overflow-hidden">
        <button @click="step1Open = !step1Open" class="w-full flex items-center justify-between px-6 sm:px-8 py-5 hover:bg-cream/60 transition-colors cursor-pointer">
          <div class="flex items-center gap-3">
            <div class="w-7 h-7 rounded-lg bg-primary-dark text-white text-xs font-bold flex items-center justify-center flex-shrink-0">1</div>
            <div class="text-left">
              <p class="text-sm font-semibold text-primary-dark">1. Basic information</p>
              <p class="text-xs text-ink/50 mt-0.5">Course title, category, format and delivery setup</p>
            </div>
          </div>
          <svg :class="step1Open ? 'rotate-180' : ''" class="w-4 h-4 text-ink/40 transition-transform duration-200" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/></svg>
        </button>

        <div v-show="step1Open" class="px-6 sm:px-8 pb-8 space-y-6 border-t border-mist">
          <div class="grid grid-cols-1 sm:grid-cols-3 gap-4 pt-6">
            <div class="sm:col-span-2">
              <label class="block text-xs font-semibold text-primary-dark mb-1">Training title <span class="text-coral">*</span></label>
              <input v-model="form.title" type="text" placeholder="e.g. Accountable Intelligence Awareness"
                class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
              <p v-if="fieldErrors.title" class="text-[11px] text-coral mt-1">{{ fieldErrors.title }}</p>
            </div>
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Category <span class="text-coral">*</span></label>
              <select v-model="form.categoryId" class="w-full border border-mist rounded-md p-3 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none">
                <option :value="null">-- Select --</option>
                <option v-for="c in refs.trainingCategories" :key="c.id" :value="c.id">{{ c.label }}</option>
              </select>
              <p v-if="fieldErrors.categoryId" class="text-[11px] text-coral mt-1">{{ fieldErrors.categoryId }}</p>
            </div>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-5 gap-4">
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Days <span class="text-coral">*</span></label>
              <input v-model="form.numberOfDays" type="number" step="0.1" min="0.1" placeholder="e.g. 0.5"
                class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
              <p v-if="fieldErrors.numberOfDays" class="text-[11px] text-coral mt-1">{{ fieldErrors.numberOfDays }}</p>
            </div>
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Mode <span class="text-coral">*</span></label>
              <select v-model="form.deliveryModeId" class="w-full border border-mist rounded-md p-3 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none">
                <option :value="null">-- Select --</option>
                <option v-for="m in refs.deliveryModes" :key="m.id" :value="m.id">{{ m.label }}</option>
              </select>
              <p v-if="fieldErrors.deliveryModeId" class="text-[11px] text-coral mt-1">{{ fieldErrors.deliveryModeId }}</p>
            </div>
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Level <span class="text-coral">*</span></label>
              <select v-model="form.levelId" class="w-full border border-mist rounded-md p-3 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none">
                <option :value="null">-- Select --</option>
                <option v-for="l in refs.trainingLevels" :key="l.id" :value="l.id">{{ l.label }}</option>
              </select>
              <p v-if="fieldErrors.levelId" class="text-[11px] text-coral mt-1">{{ fieldErrors.levelId }}</p>
            </div>
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Provider <span class="text-coral">*</span></label>
              <select v-model="form.providerTypeId" class="w-full border border-mist rounded-md p-3 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none">
                <option v-for="p in refs.trainerTypes" :key="p.id" :value="p.id">{{ p.label }}</option>
              </select>
              <p v-if="fieldErrors.providerTypeId" class="text-[11px] text-coral mt-1">{{ fieldErrors.providerTypeId }}</p>
            </div>
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Max seats</label>
              <input v-model="form.maxParticipants" type="number" min="1" placeholder="e.g. 20"
                class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none"/>
              <p v-if="fieldErrors.maxParticipants" class="text-[11px] text-coral mt-1">{{ fieldErrors.maxParticipants }}</p>
            </div>
          </div>
        </div>
      </div>

      <!-- SECTION 2 — PEDAGOGICAL DETAILS & TARGET AUDIENCE -->
      <div class="bg-white rounded-lg border border-mist shadow-xs overflow-hidden">
        <button @click="step2Open = !step2Open" class="w-full flex items-center justify-between px-6 sm:px-8 py-5 hover:bg-cream/60 transition-colors cursor-pointer">
          <div class="flex items-center gap-3">
            <div class="w-7 h-7 rounded-lg bg-primary-dark text-white text-xs font-bold flex items-center justify-center flex-shrink-0">2</div>
            <div class="text-left">
              <p class="text-sm font-semibold text-primary-dark">2. Pedagogical details & target audience</p>
              <p class="text-xs text-ink/50 mt-0.5">Outlines, outcomes, competencies and audience selection</p>
            </div>
          </div>
          <svg :class="step2Open ? 'rotate-180' : ''" class="w-4 h-4 text-ink/40 transition-transform duration-200" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/></svg>
        </button>

        <div v-show="step2Open" class="px-6 sm:px-8 pb-8 space-y-6 border-t border-mist">

          <!-- Public cible -->
          <div class="pt-6">
            <label class="block text-xs font-semibold text-primary-dark mb-2">
              Target population (Select or drag roles into the container)
            </label>

            <div @dragover.prevent @drop="handleDropSelected"
              class="min-h-[60px] p-3 rounded-lg border-2 border-dashed border-primary/40 bg-primary/5 flex flex-wrap gap-2 items-center transition-colors">
              <span v-if="selectedRoles.length === 0" class="text-xs text-ink/40 italic">
                Drag roles here or click from below to add to target audience...
              </span>
              <div v-for="role in selectedRoles" :key="role.id"
                class="bg-primary-dark text-white text-xs font-semibold px-3 py-1.5 rounded-lg flex items-center gap-2 shadow-xs">
                <span>{{ role.label }}</span>
                <button type="button" @click="removeTargetRole(role.id)" class="text-white/60 hover:text-white cursor-pointer">&times;</button>
              </div>
            </div>

            <div class="mt-3">
              <p class="text-xs font-semibold text-ink/50 mb-1.5">Available roles:</p>
              <div class="flex flex-wrap gap-2">
                <button v-for="role in availableRoles" :key="role.id" type="button" draggable="true"
                  @dragstart="handleDragStart(role.id)" @click="selectTargetRole(role.id)"
                  class="bg-cream hover:bg-mist text-primary-dark border border-mist text-xs font-medium px-2.5 py-1 rounded-md transition-colors cursor-pointer flex items-center gap-1">
                  <span>+</span> {{ role.label }}
                </button>
              </div>
            </div>
          </div>

          <!-- Description -->
          <div>
            <label class="block text-xs font-semibold text-primary-dark mb-1">Description</label>
            <textarea v-model="form.description" rows="2" placeholder="Short description of this training..."
              class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none resize-none"/>
            <p v-if="fieldErrors.description" class="text-[11px] text-coral mt-1">{{ fieldErrors.description }}</p>
          </div>

          <!-- Outline + Outcomes -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Training outline</label>
              <textarea v-model="form.outline" rows="4" placeholder="• Introduction&#10;• Key concepts&#10;• Case studies"
                class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none resize-none"/>
              <p v-if="fieldErrors.outline" class="text-[11px] text-coral mt-1">{{ fieldErrors.outline }}</p>
            </div>
            <div>
              <label class="block text-xs font-semibold text-primary-dark mb-1">Training outcomes (255 max)</label>
              <textarea v-model="form.outcomes" rows="4" maxlength="255" placeholder="• Identify key concepts&#10;• Apply framework"
                class="w-full border border-mist rounded-md p-3 text-xs text-ink focus:ring-2 focus:ring-primary focus:outline-none resize-none"/>
              <p v-if="fieldErrors.outcomes" class="text-[11px] text-coral mt-1">{{ fieldErrors.outcomes }}</p>
            </div>
          </div>

          <!-- Compétences -->
          <div class="border-t border-mist pt-4">
            <div class="flex items-center justify-between mb-3">
              <p class="text-xs font-semibold text-primary-dark">Linked competencies</p>
              <button type="button" @click="addCompetency" class="text-xs font-bold text-primary hover:underline cursor-pointer flex items-center gap-1">
                + Add competency
              </button>
            </div>

            <div v-for="(comp, ci) in form.competencies" :key="ci" class="flex items-center gap-3 mb-2">
              <select v-model="comp.competencyId" class="flex-1 border border-mist rounded-md p-2.5 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none">
                <option :value="null">-- Competency --</option>
                <option v-for="c in competences" :key="c.id" :value="c.id">{{ c.name }}</option>
              </select>
              <select v-model="comp.competencyLevelId" class="w-36 border border-mist rounded-md p-2.5 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none">
                <option :value="null">-- Level --</option>
                <option v-for="l in refs.competencyLevels" :key="l.id" :value="l.id">{{ l.label }}</option>
              </select>
              <button type="button" @click="removeCompetency(ci)" class="text-coral hover:opacity-80 p-1 cursor-pointer flex-shrink-0">&times;</button>
            </div>
          </div>
        </div>
      </div>

      <!-- SECTION 3 — MODULES & LESSONS -->
      <div class="bg-white rounded-lg border border-mist shadow-xs overflow-hidden">
        <button @click="step3Open = !step3Open" class="w-full flex items-center justify-between px-6 sm:px-8 py-5 hover:bg-cream/60 transition-colors cursor-pointer">
          <div class="flex items-center gap-3">
            <div class="w-7 h-7 rounded-lg bg-primary-dark text-white text-xs font-bold flex items-center justify-center flex-shrink-0">3</div>
            <div class="text-left">
              <p class="text-sm font-semibold text-primary-dark">3. Modules & lessons (Attachments, type & duration)</p>
              <p class="text-xs text-ink/50 mt-0.5">{{ form.modules.length }} {{ form.modules.length === 1 ? 'module' : 'modules' }} · {{ totalLessons }} {{ totalLessons === 1 ? 'lesson' : 'lessons' }}</p>
            </div>
          </div>
          <svg :class="step3Open ? 'rotate-180' : ''" class="w-4 h-4 text-ink/40 transition-transform duration-200" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/></svg>
        </button>

        <div v-show="step3Open" class="border-t border-mist">
          <div v-for="(mod, mi) in form.modules" :key="mod.key" class="border-b border-mist last:border-b-0">

            <!-- En-tête du module -->
            <div class="flex items-center gap-3 px-6 sm:px-8 py-4 bg-cream">
              <span class="w-6 h-6 rounded-md bg-primary-dark text-white text-[11px] font-bold flex items-center justify-center flex-shrink-0">{{ mi + 1 }}</span>
              <input v-model="mod.title" type="text" placeholder="Module title..."
                class="flex-1 bg-transparent border-0 border-b border-dashed border-ink/30 focus:border-primary focus:outline-none text-sm font-semibold text-primary-dark py-0.5"/>
              <button type="button" @click="addLesson(mod)" class="text-[11px] font-bold text-primary hover:underline cursor-pointer">+ Add lesson</button>
              <button type="button" @click="removeModule(mi)" class="p-1 text-coral cursor-pointer text-sm font-bold">&times;</button>
            </div>

            <!-- Leçons -->
            <div v-for="(lesson, li) in mod.lessons" :key="lesson.key" class="border-t border-mist/80">
              <div class="flex items-center gap-3 px-8 sm:px-12 py-3 bg-white">
                <span class="text-[11px] font-bold text-ink/50 w-10 flex-shrink-0">{{ mi + 1 }}.{{ li + 1 }}</span>
                <input v-model="lesson.title" type="text" placeholder="Lesson title..."
                  class="flex-1 bg-transparent border-b border-mist text-xs font-semibold py-1 focus:outline-none focus:border-primary"/>
                <button type="button" @click="lesson.expanded = !lesson.expanded" class="text-[11px] font-bold text-primary hover:underline cursor-pointer">
                  {{ lesson.expanded ? 'Collapse' : 'Configure Type, Duration & Attachments' }}
                </button>
                <button type="button" @click="removeLesson(mod, li)" class="text-coral text-xs font-bold cursor-pointer hover:opacity-80 px-1">&times;</button>
              </div>

              <!-- Détail de la leçon -->
              <div v-if="lesson.expanded" class="px-8 sm:px-16 pb-5 pt-3 space-y-4 bg-cream/30 border-t border-mist/40">
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-4 bg-white p-4 rounded-lg border border-mist shadow-xs">
                  <div>
                    <label class="block text-xs font-semibold text-ink/60 mb-1">Lesson type <span class="text-coral">*</span></label>
                    <select v-model="lesson.lessonTypeId" class="w-full border border-mist rounded-md p-2.5 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none">
                      <option v-for="t in refs.lessonTypes" :key="t.id" :value="t.id">{{ t.label }}</option>
                    </select>
                  </div>
                  <div>
                    <label class="block text-xs font-semibold text-ink/60 mb-1">Estimated duration (minutes) <span class="text-coral">*</span></label>
                    <input v-model="lesson.durationMinutes" type="number" min="5" step="5" placeholder="e.g. 30"
                      class="w-full border border-mist rounded-md p-2.5 text-xs text-ink bg-white focus:ring-2 focus:ring-primary focus:outline-none"/>
                  </div>
                </div>

                <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <!-- Import d'un PDF -->
                  <div class="bg-white p-4 rounded-lg border border-mist shadow-xs space-y-2">
                    <label class="block text-xs font-semibold text-primary-dark">Document support (PDF, 10 MB max)</label>
                    <input type="file" accept=".pdf" :disabled="uploadingKey === lesson.key" @change="handleFileSelect($event, lesson)"
                      class="block w-full text-xs text-ink file:mr-3 file:py-2 file:px-3 file:rounded-md file:border-0 file:text-xs file:font-semibold file:bg-primary/10 file:text-primary hover:file:bg-primary/20 cursor-pointer"/>
                    <p class="text-[11px] text-ink/40 italic">
                      {{ uploadingKey === lesson.key ? 'Uploading...' : 'The PDF is uploaded as soon as you select it.' }}
                    </p>
                  </div>

                  <!-- Lien externe -->
                  <div class="bg-white p-4 rounded-lg border border-mist shadow-xs space-y-2">
                    <label class="block text-xs font-semibold text-primary-dark">Add external link (Video / web resource)</label>
                    <div class="flex gap-2">
                      <input v-model="lesson.newExternalLink" type="url" placeholder="https://..."
                        class="flex-1 border border-mist rounded-md px-3 py-1.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
                      <button type="button" @click="addExternalLink(lesson)"
                        class="bg-primary text-white text-xs font-bold px-3 py-1.5 rounded-lg hover:bg-primary-dark transition-colors cursor-pointer">
                        Add link
                      </button>
                    </div>
                  </div>
                </div>

                <!-- Pièces jointes de la leçon -->
                <div>
                  <p class="text-xs font-semibold text-ink/60 mb-2">Attached supports / resources:</p>
                  <div v-if="lesson.attachments.length === 0" class="text-xs text-ink/40 italic">
                    No document or external link attached to this lesson yet.
                  </div>
                  <div class="flex flex-wrap gap-2">
                    <div v-for="(att, ai) in lesson.attachments" :key="ai"
                      class="bg-white border border-mist text-primary-dark text-xs font-medium px-3 py-2 rounded-lg flex items-center gap-2 shadow-xs">
                      <svg v-if="att.externalLink" class="w-4 h-4 flex-shrink-0 text-primary" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M13.828 10.172a4 4 0 00-5.656 0l-4 4a4 4 0 105.656 5.656l1.102-1.101m-.758-4.899a4 4 0 005.656 0l4-4a4 4 0 00-5.656-5.656l-1.1 1.1"/></svg>
                      <svg v-else class="w-4 h-4 flex-shrink-0 text-primary" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z"/></svg>
                      <div class="max-w-[200px] truncate">
                        <!-- PDF importé : le nom ouvre le fichier -->
                        <a v-if="att.fileUrl" :href="fileLink(att.fileUrl)" target="_blank" rel="noopener"
                           :title="att.name" class="font-bold truncate text-[11px] text-primary hover:underline block">{{ att.name }}</a>
                        <p v-else class="font-bold truncate text-[11px]" :title="att.name">{{ att.name }}</p>
                        <p class="text-xs text-ink/50">{{ att.fileExtension || 'LINK' }}</p>
                      </div>
                      <button type="button" @click="removeAttachment(lesson, ai)" class="text-coral font-bold text-sm hover:opacity-80 ml-1 cursor-pointer">&times;</button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div class="px-6 sm:px-8 py-5">
            <button type="button" @click="addModule"
              class="flex items-center gap-2 text-xs font-bold text-primary-dark border border-dashed border-primary-dark/30 hover:border-primary-dark hover:bg-cream rounded-lg px-4 py-3 transition-colors cursor-pointer w-full justify-center">
              + Add module
            </button>
          </div>
        </div>
      </div>

      <!-- Actions -->
      <div class="flex items-center justify-between pt-2 pb-8">
        <RouterLink to="/formations" class="px-6 py-3 text-xs font-semibold text-ink/60 hover:bg-cream rounded-lg cursor-pointer">Cancel</RouterLink>
        <button type="button" @click="handleSubmit" :disabled="saving"
          class="bg-primary hover:bg-primary-dark text-white px-8 py-3 rounded-lg text-xs font-bold shadow-xs cursor-pointer disabled:opacity-50">
          {{ saving ? 'Saving...' : 'Save' }}
        </button>
      </div>

    </main>
  </MainLayout>
</template>