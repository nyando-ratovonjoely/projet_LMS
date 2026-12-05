<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from '../../components/Toast.vue'
import MainLayout from '../../layouts/MainLayout.vue'
import { getErrorMessage, getFieldErrors } from '../../services/api'
import { getTraining } from '../../services/trainingService'
import { getQuiz, generateQuiz, updateQuiz, validateQuiz } from '../../services/quizService'

const route = useRoute()
const router = useRouter()
const trainingId = route.params.id

// ----- Données de la page -----
const training = ref(null)
const quiz = ref(null)
const questions = ref([])     // copie modifiable : { statement, answers: [4 textes], correctIndex }
const savedJson = ref('')     // état enregistré (pour savoir s'il y a des modifications)
const loading = ref(true)
const working = ref(false)    // génération / enregistrement / validation en cours
const errorMessage = ref('')
const fieldErrors = ref({})
const successMessage = ref('')

// Lettres des réponses
const letters = ['A', 'B', 'C', 'D']

// Charge le quiz et prépare une copie modifiable des questions
const loadQuiz = async () => {
  quiz.value = await getQuiz(trainingId)
  const copy = []
  for (const q of quiz.value.questions) {
    // Pas encore de bonne réponse choisie (quiz créé à la main) : null, et non -1
    const correctIndex = q.answers.findIndex(a => a.correct)
    copy.push({
      statement: q.statement,
      answers: q.answers.map(a => a.text),
      correctIndex: correctIndex === -1 ? null : correctIndex
    })
  }
  questions.value = copy
  savedJson.value = JSON.stringify(copy)
}

onMounted(async () => {
  try {
    training.value = await getTraining(trainingId)
    await loadQuiz()
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
})

// ----- États -----
const statusCode = computed(() => quiz.value?.statusCode ?? '')
const isEditable = computed(() => statusCode.value === 'GENERATED')
const hasChanges = computed(() => JSON.stringify(questions.value) !== savedJson.value)

// Nombre de questions et durée affichés : mis à jour pendant les ajouts / suppressions (quiz modifiable).
// La durée utilise les minutes par question de la configuration (via l'API) ; le backend recalcule à l'enregistrement.
const shownCount = computed(() => isEditable.value ? questions.value.length : quiz.value?.numberOfQuestions)
const shownDuration = computed(() => {
  if (!isEditable.value || !quiz.value?.minutesPerQuestion) return quiz.value?.durationMinutes
  return Math.ceil(questions.value.length * quiz.value.minutesPerQuestion)
})
const canAddQuestion = computed(() => questions.value.length < (quiz.value?.maxQuestions ?? 0))
const canRemoveQuestion = computed(() => questions.value.length > 1)

const formatDate = (date) => new Date(date).toLocaleString()

// Couleur du badge selon le statut
const statusClass = (code) => ({
  'bg-ink/10 text-ink/60 border-ink/20': code === 'NOT_GENERATED',
  'bg-gold/15 text-gold-dark border-gold/30': code === 'GENERATED',
  'bg-primary/10 text-primary border-primary/30': code === 'VALIDATED'
})

// Remet les messages à zéro avant une action
const resetMessages = () => {
  errorMessage.value = ''
  fieldErrors.value = {}
  successMessage.value = ''
}

// ----- Actions -----

// Générer le quiz (une seule fois)
const generate = async () => {
  if (!confirm('Generate the quiz with AI? This can only be done once for this training.')) return
  resetMessages()
  working.value = true
  try {
    await generateQuiz(trainingId)
    await loadQuiz()
    showToast('Quiz generated. Review the questions, then validate the quiz.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    working.value = false
  }
}

// Ajouter une question vide (4 réponses vides, aucune bonne réponse) à la fin
const addQuestion = () => {
  if (!canAddQuestion.value) return
  questions.value.push({ statement: '', answers: ['', '', '', ''], correctIndex: null })
}

// Supprimer une question (après confirmation) ; les numéros suivants se décalent
const removeQuestion = (index) => {
  if (!canRemoveQuestion.value) return
  if (!confirm(`Delete question ${index + 1}? The change is saved with "Save".`)) return
  questions.value.splice(index, 1)
}

// Enregistrer les corrections
const save = async () => {
  resetMessages()
  working.value = true
  try {
    await updateQuiz(trainingId, { questions: questions.value })
    await loadQuiz()
    showToast('Changes saved.')
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
    fieldErrors.value = getFieldErrors(error)
  } finally {
    working.value = false
  }
}

// Valider le quiz (en enregistrant d'abord les corrections éventuelles)
const validate = async () => {
  if (!confirm('Validate this quiz? It will become final and can no longer be modified.')) return
  resetMessages()
  working.value = true
  try {
    if (hasChanges.value) {
      await updateQuiz(trainingId, { questions: questions.value })
    }
    await validateQuiz(trainingId)
    showToast('Quiz validated.')
    router.push(`/formations/${trainingId}?tab=quiz`)
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
    fieldErrors.value = getFieldErrors(error)
  } finally {
    working.value = false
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
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253"/></svg>
        </div>
        <div class="space-y-0.5 min-w-0">
          <h1 class="text-xl font-bold tracking-tight text-ink leading-tight">
            Quiz
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/60 truncate" :title="training ? training.title : ''">
            {{ training ? training.title : 'Loading...' }}
          </p>
        </div>
      </div>

      <RouterLink :to="`/formations/${trainingId}`" class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-colors cursor-pointer">
        <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
        Back to training
      </RouterLink>
      </div>
    </header>

    <main class="w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-6">

      <div v-if="loading" class="p-12 text-center text-ink/40 text-sm bg-white rounded-lg border border-mist">
        Loading...
      </div>

      <template v-else-if="quiz">

        <!-- Messages -->
        <div v-if="errorMessage" class="sticky top-[calc(4.5rem+1px)] z-[5] bg-white border border-coral/40 border-l-4 border-l-coral text-coral shadow-sm text-xs font-semibold rounded-lg p-4">
          <p>{{ errorMessage }}</p>
          <ul v-if="Object.keys(fieldErrors).length > 0" class="mt-2 list-disc pl-5 font-normal space-y-0.5">
            <li v-for="(message, field) in fieldErrors" :key="field">{{ message }}</li>
          </ul>
        </div>

        <!-- Résumé du quiz -->
        <div class="bg-white rounded-lg border border-mist shadow-xs p-6 flex flex-wrap items-center gap-x-8 gap-y-3">
          <div>
            <p class="text-xs font-semibold text-ink/50">Questions</p>
            <p class="text-sm font-bold text-primary-dark">{{ shownCount }}</p>
          </div>
          <div>
            <p class="text-xs font-semibold text-ink/50">Duration</p>
            <p class="text-sm font-bold text-primary-dark">{{ shownDuration }} min</p>
          </div>
          <div>
            <p class="text-xs font-semibold text-ink/50">Lessons</p>
            <p class="text-sm font-bold text-primary-dark">{{ quiz.totalLessonMinutes }} min</p>
          </div>
          <div v-if="quiz.generatedAt">
            <p class="text-xs font-semibold text-ink/50">Created</p>
            <p class="text-sm font-bold text-primary-dark">{{ formatDate(quiz.generatedAt) }}</p>
          </div>
        </div>

        <!-- Pas encore de quiz : génération -->
        <div v-if="statusCode === 'NOT_GENERATED'" class="bg-white rounded-lg border border-mist shadow-xs p-8 text-center space-y-3">
          <p class="text-sm font-bold text-primary-dark">One quiz per training</p>
          <p class="text-xs text-ink/60 max-w-md mx-auto">
            Based on {{ quiz.totalLessonMinutes }} minutes of lessons (2 questions per hour, at least 5),
            the AI will propose {{ quiz.numberOfQuestions }} multiple-choice questions for a {{ quiz.durationMinutes }}-minute quiz.
            The quiz can be generated only once. You will then review and validate it.
          </p>
          <p v-if="quiz.totalLessonMinutes === 0" class="text-xs text-coral font-semibold">
            Add at least one lesson to this training before generating its quiz.
          </p>
          <button
            v-else
            @click="generate"
            :disabled="working"
            class="bg-primary hover:bg-primary-dark text-white px-5 py-2.5 rounded-lg text-xs font-bold cursor-pointer transition-colors disabled:opacity-50 disabled:cursor-wait"
          >
            {{ working ? 'Generating... (this can take a few seconds)' : 'Generate quiz with AI' }}
          </button>
        </div>

        <!-- Quiz validé : lecture seule -->
        <div v-if="statusCode === 'VALIDATED'" class="bg-primary/10 border border-primary/30 text-primary text-xs font-semibold rounded-lg p-4 flex items-center gap-2">
          <svg class="w-4 h-4 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/></svg> This quiz is validated and final. It can no longer be modified.
        </div>

        <!-- Questions -->
        <div v-for="(question, qi) in questions" :key="qi" class="bg-white rounded-lg border border-mist shadow-xs p-6 space-y-3">
          <div class="flex items-start gap-3">
            <span class="w-7 h-7 rounded-lg bg-primary-dark text-white text-xs font-bold flex items-center justify-center flex-shrink-0">{{ qi + 1 }}</span>
            <textarea
              v-model="question.statement"
              :disabled="!isEditable"
              rows="2"
              class="flex-1 border border-mist rounded-md p-2.5 text-xs font-semibold text-primary-dark focus:ring-2 focus:ring-primary focus:outline-none resize-none disabled:bg-cream/40"
            ></textarea>
            <!-- Supprimer la question (quiz modifiable ; pas la dernière) -->
            <button
              v-if="isEditable"
              @click="removeQuestion(qi)"
              :disabled="!canRemoveQuestion || working"
              title="Delete question" aria-label="Delete question"
              class="text-coral/70 hover:text-coral p-1 transition-colors cursor-pointer disabled:opacity-30 disabled:cursor-not-allowed"
            >
              <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16"/></svg>
            </button>
          </div>

          <div class="space-y-2 pl-10">
            <label
              v-for="(answer, ai) in question.answers"
              :key="ai"
              :class="question.correctIndex === ai ? 'border-primary bg-primary/5' : 'border-mist'"
              class="flex items-center gap-3 border rounded-lg px-3 py-2"
            >
              <!-- Bonne réponse : un seul bouton radio coché par question -->
              <input
                type="radio"
                :name="`correct-${qi}`"
                :value="ai"
                v-model="question.correctIndex"
                :disabled="!isEditable"
                class="accent-primary cursor-pointer"
              />
              <span class="text-[11px] font-bold text-ink/50 w-4">{{ letters[ai] }}</span>
              <input
                v-model="question.answers[ai]"
                :disabled="!isEditable"
                type="text"
                class="flex-1 bg-transparent text-xs text-ink focus:outline-none disabled:text-ink/80"
              />
              <span v-if="question.correctIndex === ai" class="text-xs font-semibold text-primary">Correct</span>
            </label>
          </div>
        </div>

        <!-- Ajouter une question vide (quiz modifiable ; maximum lu dans la configuration) -->
        <div v-if="isEditable" class="flex justify-center">
          <button
            @click="addQuestion"
            :disabled="!canAddQuestion || working"
            :title="canAddQuestion ? 'Add an empty question at the end' : `${quiz.maxQuestions} questions maximum`"
            class="border border-dashed border-mist text-primary-dark hover:bg-cream px-5 py-2.5 rounded-lg text-xs font-bold cursor-pointer transition-colors disabled:opacity-40 disabled:cursor-not-allowed"
          >
            + Add question
          </button>
        </div>

        <!-- Actions (quiz généré, non validé) -->
        <div v-if="isEditable" class="flex items-center justify-end gap-3 pb-8">
          <span v-if="hasChanges" class="text-[11px] text-gold-dark font-semibold">Unsaved changes</span>
          <button
            @click="save"
            :disabled="working || !hasChanges"
            class="text-xs font-semibold text-primary-dark border border-mist hover:bg-cream px-5 py-2.5 rounded-lg cursor-pointer disabled:opacity-40 disabled:cursor-not-allowed"
          >
            Save
          </button>
          <button
            @click="validate"
            :disabled="working"
            class="bg-primary hover:bg-primary-dark text-white px-6 py-2.5 rounded-lg text-xs font-bold cursor-pointer transition-colors disabled:opacity-50"
          >
            Validate quiz
          </button>
        </div>

      </template>

      <div v-else class="bg-coral/10 border border-coral/30 text-coral text-xs font-semibold rounded-lg p-4">
        {{ errorMessage || 'Quiz not found.' }}
      </div>
    </main>
  </MainLayout>
</template>