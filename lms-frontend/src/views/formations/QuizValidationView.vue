<script setup>
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import MainLayout from '../../layouts/MainLayout.vue'
import { useFormationsStore } from '../../stores/formations'

const route = useRoute()
const formationsStore = useFormationsStore()

const formation = computed(() => formationsStore.getFormationById(route.params.id) || null)

// Number of questions / duration computed from the formation's duration
const quizQuestionsCount = computed(() => Math.max(5, Math.round((formation.value?.numberOfDays || 1) * 5)))
const quizDurationMinutes = computed(() => quizQuestionsCount.value * 2)

// idle -> generating -> review -> validated
const quizMode = ref(formation.value?.quiz ? 'validated' : 'idle')
const draftQuiz = ref(null)

const buildDraftQuestions = (f) => {
  const lessonTitles = (f.modules || []).flatMap(m => (m.lessons || []).map(l => l.title)).filter(Boolean)
  const count = quizQuestionsCount.value
  return Array.from({ length: count }, (_, i) => {
    const topic = lessonTitles[i % lessonTitles.length] || f.title
    return {
      id: `q-${Date.now()}-${i}`,
      text: `Which statement best reflects a key idea from "${topic}"?`,
      correctOptionId: 'a',
      options: [
        { id: 'a', text: 'Option A – to be refined' },
        { id: 'b', text: 'Option B – to be refined' },
        { id: 'c', text: 'Option C – to be refined' },
        { id: 'd', text: 'Option D – to be refined' }
      ]
    }
  })
}

const handleGenerateQuiz = () => {
  quizMode.value = 'generating'
  setTimeout(() => {
    draftQuiz.value = { questions: buildDraftQuestions(formation.value) }
    quizMode.value = 'review'
  }, 1200)
}

const handleEditQuiz = () => {
  draftQuiz.value = { questions: formation.value.quiz.questions.map(q => ({ ...q, options: q.options.map(o => ({ ...o })) })) }
  quizMode.value = 'review'
}

const handleDiscardDraft = () => {
  draftQuiz.value = null
  quizMode.value = formation.value?.quiz ? 'validated' : 'idle'
}

const addQuestion = () => {
  draftQuiz.value.questions.push({
    id: `q-${Date.now()}`,
    text: '',
    correctOptionId: 'a',
    options: [
      { id: 'a', text: '' },
      { id: 'b', text: '' },
      { id: 'c', text: '' },
      { id: 'd', text: '' }
    ]
  })
}

const removeQuestion = (questionId) => {
  draftQuiz.value.questions = draftQuiz.value.questions.filter(q => q.id !== questionId)
}

const canValidateQuiz = computed(() => {
  if (!draftQuiz.value || draftQuiz.value.questions.length === 0) return false
  return draftQuiz.value.questions.every(q =>
    q.text.trim() && q.options.every(o => o.text.trim()) && q.correctOptionId
  )
})

const handleValidateQuiz = () => {
  if (!canValidateQuiz.value) return
  const quiz = {
    questions: draftQuiz.value.questions,
    questionsCount: quizQuestionsCount.value,
    durationMinutes: quizDurationMinutes.value,
    validatedAt: new Date().toISOString()
  }
  formationsStore.saveQuiz({ formationId: formation.value.id, quiz })
  draftQuiz.value = null
  quizMode.value = 'validated'
}
</script>

<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <div v-if="!formation" class="flex-1 flex items-center justify-center text-sm text-ink/50">
      Formation not found.
    </div>

    <template v-else>
      <!-- Top Bar -->
      <header class="bg-white border-b border-mist px-6 sm:px-12 py-6 sticky top-0 z-10 shadow-xs">
        <div class="flex items-center gap-4 mb-4">
          <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink hover:bg-cream">
            <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
          </button>
          <RouterLink :to="`/formations/${formation.id}`" class="text-ink/70 hover:text-primary-dark text-xs font-semibold flex items-center gap-2 cursor-pointer">
            <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
            Back to Formation
          </RouterLink>
        </div>

        <div>
          <p class="text-[11px] font-semibold text-ink/50">{{ formation.title }}</p>
          <h1 class="text-lg font-bold text-primary-dark leading-snug mt-1">Quiz Validation</h1>
        </div>
      </header>

      <main class="p-6 sm:p-10 max-w-3xl w-full mx-auto space-y-6">

        <!-- STATE 1: nothing generated yet -->
        <div v-if="quizMode === 'idle'" class="bg-white rounded-xl border border-mist shadow-xs p-8 text-center space-y-3">
          <p class="text-sm font-bold text-primary-dark">One AI-generated quiz per formation</p>
          <p class="text-xs text-ink/60 max-w-md mx-auto">
            Based on this formation's duration ({{ formation.numberOfDays }} day(s)), the AI will draft
            <strong>{{ quizQuestionsCount }} questions</strong> with a suggested passing time of
            <strong>{{ quizDurationMinutes }} minutes</strong>. You'll be able to edit everything before validating.
          </p>
          <button @click="handleGenerateQuiz" class="bg-primary hover:bg-primary-dark text-white px-5 py-2.5 rounded-lg text-xs font-bold cursor-pointer transition-colors">
            Generate Quiz with AI
          </button>
        </div>

        <!-- STATE 2: generation in progress (simulated) -->
        <div v-else-if="quizMode === 'generating'" class="bg-white rounded-xl border border-mist shadow-xs p-10 text-center space-y-3">
          <div class="w-8 h-8 border-2 border-primary/30 border-t-primary rounded-full animate-spin mx-auto"></div>
          <p class="text-xs font-semibold text-ink/60">AI is drafting {{ quizQuestionsCount }} questions...</p>
        </div>

        <!-- STATE 3: editable quiz, pending validation -->
        <div v-else-if="quizMode === 'review'" class="space-y-4">
          <div class="bg-gold/10 border border-gold/30 rounded-xl p-4 flex items-center justify-between flex-wrap gap-3">
            <p class="text-xs font-semibold text-gold-dark">
              🤖 AI proposal — review and edit each question, then validate to save the quiz.
            </p>
            <span class="text-sm font-extrabold text-gold-dark bg-white border border-gold/40 px-4 py-2 rounded-lg shadow-xs whitespace-nowrap">
              📝 {{ draftQuiz.questions.length }} questions · ⏱️ {{ quizDurationMinutes }} min
            </span>
          </div>

          <div v-for="(q, qi) in draftQuiz.questions" :key="q.id" class="bg-white rounded-xl border border-mist shadow-xs p-5 space-y-3">
            <div class="flex items-start gap-3">
              <span class="w-6 h-6 rounded-md bg-primary-dark text-white text-[10px] font-bold flex items-center justify-center flex-shrink-0 mt-0.5">{{ qi + 1 }}</span>
              <input v-model="q.text" type="text" placeholder="Question text..." class="flex-1 border border-mist rounded-lg p-2.5 text-xs font-semibold text-primary-dark focus:ring-2 focus:ring-primary focus:outline-none"/>
              <button type="button" @click="removeQuestion(q.id)" class="text-coral p-1 cursor-pointer flex-shrink-0" title="Remove question">
                <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12"/></svg>
              </button>
            </div>

            <div class="pl-9 space-y-2">
              <div v-for="opt in q.options" :key="opt.id" class="flex items-center gap-2">
                <input
                  type="radio"
                  :name="'correct-' + q.id"
                  :value="opt.id"
                  v-model="q.correctOptionId"
                  class="text-primary focus:ring-primary"
                  title="Mark as correct answer"
                />
                <input
                  v-model="opt.text"
                  type="text"
                  placeholder="Option text..."
                  :class="q.correctOptionId === opt.id ? 'border-primary bg-primary/5' : 'border-mist'"
                  class="flex-1 border rounded-lg p-2 text-xs focus:ring-2 focus:ring-primary focus:outline-none"
                />
              </div>
            </div>
          </div>

          <button type="button" @click="addQuestion" class="w-full border border-dashed border-primary-dark/30 hover:border-primary-dark hover:bg-cream text-xs font-bold text-primary-dark rounded-lg px-4 py-3 cursor-pointer transition-all">
            + Add Question
          </button>

          <div class="flex items-center justify-end gap-3 pt-2 pb-8">
            <button type="button" @click="handleDiscardDraft" class="px-5 py-2.5 text-xs font-semibold text-ink/60 hover:bg-cream rounded-lg cursor-pointer">
              Cancel
            </button>
            <button
              type="button"
              @click="handleValidateQuiz"
              :disabled="!canValidateQuiz"
              :class="canValidateQuiz ? 'bg-primary hover:bg-primary-dark cursor-pointer' : 'bg-primary/40 cursor-not-allowed'"
              class="text-white px-6 py-2.5 rounded-lg text-xs font-bold shadow-xs transition-all"
            >
              Validate Quiz
            </button>
          </div>
        </div>

        <!-- STATE 4: quiz validated -->
        <div v-else-if="quizMode === 'validated'" class="space-y-4">
          <div class="bg-primary/10 border border-primary/30 rounded-xl p-4 flex items-center justify-between flex-wrap gap-3">
            <p class="text-xs font-bold text-primary">✅ Quiz validated</p>
            <span class="text-sm font-extrabold text-primary bg-white border border-primary/40 px-4 py-2 rounded-lg shadow-xs whitespace-nowrap">
              📝 {{ formation.quiz.questions.length }} questions · ⏱️ {{ formation.quiz.durationMinutes }} min
            </span>
            <div class="flex items-center gap-3">
              <button @click="handleEditQuiz" class="text-xs font-bold text-primary hover:underline cursor-pointer">Edit</button>
              <button @click="handleGenerateQuiz" class="text-xs font-bold text-primary hover:underline cursor-pointer">Regenerate with AI</button>
            </div>
          </div>

          <div v-for="(q, qi) in formation.quiz.questions" :key="q.id" class="bg-white rounded-xl border border-mist shadow-xs p-5">
            <p class="text-xs font-semibold text-primary-dark mb-2">{{ qi + 1 }}. {{ q.text }}</p>
            <div class="pl-4 space-y-1">
              <p
                v-for="opt in q.options"
                :key="opt.id"
                :class="opt.id === q.correctOptionId ? 'text-primary font-semibold' : 'text-ink/70'"
                class="text-xs flex items-center gap-1.5"
              >
                <span>{{ opt.id === q.correctOptionId ? '✅' : '○' }}</span> {{ opt.text }}
              </p>
            </div>
          </div>
        </div>

      </main>
    </template>
  </MainLayout>
</template>
