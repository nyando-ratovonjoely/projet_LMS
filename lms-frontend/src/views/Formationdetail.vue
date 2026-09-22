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

    <div v-if="!formation" class="flex-1 flex items-center justify-center text-sm text-[#252A29]/50">
      Formation not found.
    </div>

    <!-- Main Workspace -->
    <div v-else class="flex-1 flex flex-col min-w-0 overflow-y-auto">

      <!-- Top Bar -->
      <header class="bg-white border-b border-[#E7ECE8] px-6 sm:px-12 py-6 sticky top-0 z-10 shadow-xs">
        <button @click="$emit('navigate-back')" class="text-[#252A29]/70 hover:text-[#073F3B] text-xs font-semibold flex items-center gap-2 mb-4 cursor-pointer">
          <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
          Back to Catalog
        </button>

        <div class="flex flex-col sm:flex-row sm:items-start sm:justify-between gap-4">
          <div class="min-w-0">
            <div class="flex items-center gap-2 flex-wrap">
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
              <span class="text-[11px] font-semibold text-[#252A29]/50">{{ formation.category }}</span>
              <span class="text-[11px] font-semibold text-[#252A29]/50">· ⏱️ {{ formation.numberOfDays }} day(s)</span>
            </div>
            <h1 class="text-lg font-bold text-[#073F3B] leading-snug mt-1">{{ formation.title }}</h1>
            <p class="text-xs text-[#252A29]/60 mt-1 max-w-2xl">{{ formation.description || 'No description provided for this course.' }}</p>
          </div>

          <div class="flex items-center gap-2 flex-shrink-0">
            <button @click="$emit('edit-formation', formation)" class="text-[#252A29]/70 hover:text-[#073F3B] px-4 py-2.5 rounded-lg text-xs font-semibold border border-[#E7ECE8] hover:bg-[#F8F6F0] transition-all cursor-pointer">
              Edit Course
            </button>
            <button
              v-if="formation.status === 'DRAFT'"
              @click="handlePublish"
              class="bg-[#073F3B] hover:bg-[#16756F] text-white px-4 py-2.5 rounded-lg text-xs font-bold shadow-xs transition-all cursor-pointer"
            >
              Publish
            </button>
          </div>
        </div>

        <!-- Tabs -->
        <nav class="flex items-center gap-1 mt-6 -mb-6 overflow-x-auto">
          <button
            v-for="tab in tabs"
            :key="tab.id"
            @click="activeTab = tab.id"
            :class="activeTab === tab.id
              ? 'border-[#16756F] text-[#16756F]'
              : 'border-transparent text-[#252A29]/50 hover:text-[#073F3B]'"
            class="px-4 py-3 text-xs font-bold uppercase tracking-wider border-b-2 whitespace-nowrap transition-colors cursor-pointer"
          >
            {{ tab.label }}
            <span v-if="tab.count !== undefined" class="ml-1 text-[10px] font-semibold text-[#252A29]/40">({{ tab.count }})</span>
          </button>
        </nav>
      </header>

      <!-- Tab Content -->
      <main class="p-6 sm:p-10 max-w-5xl w-full mx-auto space-y-6">

        <!-- ===================== OVERVIEW ===================== -->
        <div v-if="activeTab === 'overview'" class="space-y-4">

          <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-6 grid grid-cols-2 sm:grid-cols-4 gap-5">
            <div>
              <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider mb-1">Mode</p>
              <p class="text-xs font-semibold text-[#073F3B]">{{ formatEnum(formation.mode) || '—' }}</p>
            </div>
            <div>
              <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider mb-1">Level</p>
              <p class="text-xs font-semibold text-[#073F3B]">{{ formatEnum(formation.level) || '—' }}</p>
            </div>
            <div>
              <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider mb-1">Provider</p>
              <p class="text-xs font-semibold text-[#073F3B]">{{ formatEnum(formation.provider) || '—' }}</p>
            </div>
            <div>
              <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider mb-1">Max Participants</p>
              <p class="text-xs font-semibold text-[#073F3B]">{{ formation.maxParticipants || '—' }}</p>
            </div>
          </div>

          <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-6">
            <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider mb-2">Target Population</p>
            <div v-if="(formation.targetPopulation || []).length" class="flex flex-wrap gap-1.5">
              <span v-for="role in formation.targetPopulation" :key="role" class="bg-[#F8F6F0] text-[#073F3B] text-[10px] px-2 py-1 rounded border border-[#E7ECE8]">
                {{ role }}
              </span>
            </div>
            <p v-else class="text-xs text-[#252A29]/40 italic">No target population defined.</p>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-6">
              <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider mb-2">Training Outline</p>
              <p v-if="formation.outline" class="text-xs text-[#252A29]/80 whitespace-pre-line leading-relaxed">{{ formation.outline }}</p>
              <p v-else class="text-xs text-[#252A29]/40 italic">No outline provided.</p>
            </div>
            <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-6">
              <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider mb-2">Training Outcomes</p>
              <p v-if="formation.outcomes" class="text-xs text-[#252A29]/80 whitespace-pre-line leading-relaxed">{{ formation.outcomes }}</p>
              <p v-else class="text-xs text-[#252A29]/40 italic">No outcomes provided.</p>
            </div>
          </div>

          <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-6">
            <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider mb-2">Linked Competencies</p>
            <table v-if="(formation.competencies || []).filter(c => c.name).length" class="w-full text-left border-collapse">
              <thead>
                <tr class="border-b border-[#E7ECE8] text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider">
                  <th class="py-2 pr-4">Competency</th>
                  <th class="py-2">Level</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-[#E7ECE8]/60">
                <tr v-for="(comp, ci) in formation.competencies.filter(c => c.name)" :key="ci">
                  <td class="py-2 pr-4 text-xs font-semibold text-[#073F3B]">{{ comp.name }}</td>
                  <td class="py-2 text-xs text-[#252A29]/70">{{ formatEnum(comp.level) || '—' }}</td>
                </tr>
              </tbody>
            </table>
            <p v-else class="text-xs text-[#252A29]/40 italic">No competencies linked.</p>
          </div>
        </div>

        <!-- ===================== MODULES ===================== -->
        <div v-else-if="activeTab === 'modules'" class="space-y-4">
          <div v-if="!formation.modules || formation.modules.length === 0" class="bg-white p-10 rounded-xl border border-[#E7ECE8] text-center">
            <p class="text-sm text-[#252A29]/50">No modules have been added to this formation yet.</p>
            <button @click="$emit('edit-formation', formation)" class="mt-3 text-xs font-bold text-[#16756F] hover:underline cursor-pointer">
              Add modules in the edit form →
            </button>
          </div>

          <div v-for="(mod, mi) in formation.modules" :key="mod.id" class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs overflow-hidden">
            <div class="flex items-center gap-3 px-6 py-4 bg-[#F8F6F0] border-b border-[#E7ECE8]">
              <span class="w-6 h-6 rounded-md bg-[#073F3B] text-white text-[10px] font-bold flex items-center justify-center flex-shrink-0">{{ mi + 1 }}</span>
              <p class="text-sm font-bold text-[#073F3B]">{{ mod.title }}</p>
            </div>
            <div v-for="(lesson, li) in mod.lessons" :key="lesson.id" class="border-t border-[#E7ECE8]/60">
              <button
                type="button"
                @click="toggleLesson(mod.id, lesson.id)"
                class="w-full flex items-center gap-3 px-6 py-3 text-left cursor-pointer hover:bg-[#F8F6F0]/50 transition-colors"
              >
                <span class="text-[10px] font-bold text-[#252A29]/40 w-10 flex-shrink-0">{{ mi + 1 }}.{{ li + 1 }}</span>
                <div class="flex-1 min-w-0">
                  <p class="text-xs font-semibold text-[#252A29] truncate">{{ lesson.title }}</p>
                  <p class="text-[10px] text-[#252A29]/50">{{ lesson.type }} · {{ lesson.duration }} min · {{ (lesson.attachments || []).length }} attachment(s)</p>
                </div>
                <svg :class="isLessonOpen(mod.id, lesson.id) ? 'rotate-180' : ''" class="w-3.5 h-3.5 text-[#252A29]/40 transition-transform flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
                </svg>
              </button>

              <div v-if="isLessonOpen(mod.id, lesson.id)" class="px-6 pb-4 pl-16 space-y-2 bg-[#F8F6F0]/30">
                <div v-if="!lesson.attachments || lesson.attachments.length === 0" class="text-xs text-[#252A29]/40 italic">
                  No document or external link attached to this lesson.
                </div>
                <div v-for="(att, ai) in lesson.attachments" :key="ai" class="flex items-center gap-2 bg-white border border-[#E7ECE8] rounded-lg px-3 py-2">
                  <span>{{ att.type === 'FILE' ? '📄' : '🔗' }}</span>
                  <a
                    v-if="getFileHref(att)"
                    :href="getFileHref(att)"
                    target="_blank"
                    rel="noopener"
                    :download="att.type === 'FILE' ? att.name : null"
                    class="text-xs font-medium text-[#16756F] hover:underline break-all"
                  >
                    {{ att.name }}
                  </a>
                  <span v-else class="text-xs font-medium text-[#252A29]/60 break-all" title="File preview unavailable for this demo record">
                    {{ att.name }}
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- ===================== SESSIONS ===================== -->
        <div v-else-if="activeTab === 'sessions'" class="space-y-4">
          <div class="flex items-center justify-between">
            <p class="text-xs font-bold text-[#073F3B] uppercase tracking-wider">Training Session(s) ({{ (formation.sessions || []).length }})</p>
            <button @click="isAddSessionOpen = !isAddSessionOpen" class="text-xs font-bold text-[#16756F] hover:underline cursor-pointer">
              {{ isAddSessionOpen ? '← Cancel' : '+ Add Session' }}
            </button>
          </div>

          <div v-if="isAddSessionOpen" class="bg-white p-5 rounded-xl border border-[#E7ECE8] shadow-xs space-y-4">
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="block text-[10px] font-bold text-[#073F3B] uppercase mb-1">Start Date *</label>
                <input v-model="sessionForm.startDate" type="date" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
              <div>
                <label class="block text-[10px] font-bold text-[#073F3B] uppercase mb-1">End Date *</label>
                <input v-model="sessionForm.endDate" type="date" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
            </div>
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="block text-[10px] font-bold text-[#073F3B] uppercase mb-1">Mode *</label>
                <select v-model="sessionForm.mode" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
                  <option value="FACE_TO_FACE">Face-to-Face</option>
                  <option value="VIRTUAL">Virtual</option>
                  <option value="HYBRID">Hybrid</option>
                  <option value="ELEARNING">E-Learning</option>
                </select>
              </div>
              <div>
                <label class="block text-[10px] font-bold text-[#073F3B] uppercase mb-1">Max Participants</label>
                <input v-model="sessionForm.maxParticipants" type="number" min="1" placeholder="e.g. 20" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
            </div>
            <div class="flex justify-end">
              <button @click="handleAddSession" class="bg-[#16756F] hover:bg-[#073F3B] text-white px-4 py-2 rounded-lg text-xs font-bold cursor-pointer">
                Create Session
              </button>
            </div>
          </div>

          <div v-if="(formation.sessions || []).length === 0 && !isAddSessionOpen" class="bg-white p-10 rounded-xl border border-[#E7ECE8] text-center">
            <p class="text-sm text-[#252A29]/50">No sessions scheduled yet for this formation.</p>
          </div>

          <div v-for="session in formation.sessions" :key="session.id" class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs overflow-hidden">
            <button
              type="button"
              @click="toggleSession(session.id)"
              class="w-full flex items-center justify-between gap-3 px-5 py-4 text-left cursor-pointer hover:bg-[#F8F6F0]/50 transition-colors"
            >
              <div>
                <p class="text-sm font-bold text-[#073F3B]">{{ session.label }}</p>
                <p class="text-xs text-[#252A29]/50 mt-0.5">{{ session.startDate }} → {{ session.endDate }} · {{ formatEnum(session.mode) }}</p>
              </div>
              <div class="flex items-center gap-3 flex-shrink-0">
                <span class="text-[10px] font-bold text-[#252A29]/50 uppercase">
                  {{ (session.assignedTrainerIds || []).length }} trainer(s)
                </span>
                <svg :class="isSessionOpen(session.id) ? 'rotate-180' : ''" class="w-3.5 h-3.5 text-[#252A29]/40 transition-transform" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
                </svg>
              </div>
            </button>

            <div v-if="isSessionOpen(session.id)" class="px-5 pb-4 border-t border-[#E7ECE8]/60 pt-3 space-y-3">
              <div v-if="session.country || session.room" class="grid grid-cols-2 gap-4">
                <div>
                  <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider">Country</p>
                  <p class="text-xs font-semibold text-[#073F3B]">{{ session.country || '—' }}</p>
                </div>
                <div>
                  <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider">Room</p>
                  <p class="text-xs font-semibold text-[#073F3B]">{{ session.room || '—' }}</p>
                </div>
              </div>

              <div v-if="session.meetingLink">
                <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider">Meeting Link</p>
                <a :href="session.meetingLink" target="_blank" rel="noopener" class="text-xs font-medium text-[#16756F] hover:underline break-all">
                  {{ session.meetingLink }}
                </a>
              </div>

              <div>
                <p class="text-[10px] font-bold text-[#252A29]/50 uppercase tracking-wider">Assigned Trainers</p>
                <div v-if="sessionTrainerNames(session).length === 0" class="text-xs text-[#252A29]/40 italic">
                  No trainer assigned to this session yet.
                </div>
                <div v-else class="flex flex-wrap gap-1.5 mt-1">
                  <span v-for="name in sessionTrainerNames(session)" :key="name" class="bg-[#F8F6F0] text-[#073F3B] text-[10px] px-2 py-1 rounded border border-[#E7ECE8]">
                    {{ name }}
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- ===================== TRAINERS (ATTRIBUTION) ===================== -->
        <div v-else-if="activeTab === 'trainers'" class="space-y-4">

          <div v-if="formation.status === 'DRAFT'" class="bg-[#D6A33A]/10 border border-[#D6A33A]/30 text-[#9E731C] text-xs font-semibold p-4 rounded-xl">
            Trainer assignment is only available once this formation is published.
          </div>

          <template v-else>
            <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-5 space-y-3">
              <p class="text-xs font-bold text-[#073F3B] uppercase tracking-wider">Assigned Trainers ({{ assignedTrainers.length }})</p>

              <div v-if="assignedTrainers.length === 0" class="text-xs text-[#252A29]/40 italic">
                No trainer assigned to this formation yet.
              </div>

              <div v-for="trainer in assignedTrainers" :key="trainer.id" class="flex items-center justify-between border border-[#E7ECE8] rounded-lg px-4 py-2.5">
                <div class="flex items-center gap-3">
                  <div class="w-8 h-8 rounded-full bg-[#073F3B]/10 text-[#073F3B] font-bold flex items-center justify-center text-xs flex-shrink-0">
                    {{ trainer.firstName.charAt(0) }}{{ trainer.lastName.charAt(0) }}
                  </div>
                  <div>
                    <p class="text-xs font-semibold text-[#073F3B]">{{ trainer.firstName }} {{ trainer.lastName }}</p>
                    <p class="text-[10px] text-[#252A29]/50">{{ trainer.specialty }}</p>
                  </div>
                </div>
                <button @click="removeTrainer(trainer.id)" class="text-[#D9684A] text-xs font-semibold hover:underline cursor-pointer">
                  Remove
                </button>
              </div>
            </div>

            <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-5 space-y-3">
              <p class="text-xs font-bold text-[#073F3B] uppercase tracking-wider">Assign a Trainer</p>

              <div v-if="availableTrainers.length === 0" class="text-xs text-[#252A29]/40 italic">
                All active trainers are already assigned to this formation.
              </div>

              <div v-else class="flex flex-wrap gap-2 items-center">
                <button
                  v-for="trainer in suggestedTrainers"
                  :key="trainer.id"
                  @click="addTrainer(trainer.id)"
                  class="bg-[#F8F6F0] hover:bg-[#E7ECE8] text-[#073F3B] border border-[#E7ECE8] text-xs font-medium px-2.5 py-1.5 rounded-lg transition-all cursor-pointer flex items-center gap-1.5"
                >
                  <span>+</span> {{ trainer.firstName }} {{ trainer.lastName }}
                  <span class="text-[10px] text-[#252A29]/40">({{ trainer.trainerTypeLabel }})</span>
                </button>

                <button
                  v-if="hasOtherTrainers"
                  @click="isOthersSearchOpen = !isOthersSearchOpen"
                  :class="isOthersSearchOpen ? 'bg-[#073F3B] text-white' : 'bg-white text-[#073F3B] border border-[#E7ECE8] hover:bg-[#F8F6F0]'"
                  class="text-xs font-bold px-2.5 py-1.5 rounded-lg transition-all cursor-pointer"
                >
                  {{ isOthersSearchOpen ? '← Close' : 'Others' }}
                </button>
              </div>

              <div v-if="isOthersSearchOpen" class="pt-2 border-t border-[#E7ECE8] space-y-2">
                <input
                  v-model="othersSearchQuery"
                  type="text"
                  placeholder="Search a trainer by name or specialty..."
                  class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"
                />
                <div v-if="filteredOtherTrainers.length === 0" class="text-xs text-[#252A29]/40 italic">
                  No trainer matches your search.
                </div>
                <div v-else class="flex flex-wrap gap-2">
                  <button
                    v-for="trainer in filteredOtherTrainers"
                    :key="trainer.id"
                    @click="addTrainer(trainer.id)"
                    class="bg-[#F8F6F0] hover:bg-[#E7ECE8] text-[#073F3B] border border-[#E7ECE8] text-xs font-medium px-2.5 py-1.5 rounded-lg transition-all cursor-pointer flex items-center gap-1.5"
                  >
                    <span>+</span> {{ trainer.firstName }} {{ trainer.lastName }}
                    <span class="text-[10px] text-[#252A29]/40">({{ trainer.trainerTypeLabel }})</span>
                  </button>
                </div>
              </div>
            </div>
          </template>
        </div>

        <!-- ===================== QUIZ ===================== -->
        <div v-else-if="activeTab === 'quiz'" class="space-y-4">
          <div v-if="!formation.quiz" class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-8 text-center space-y-3">
            <p class="text-sm font-bold text-[#073F3B]">One AI-generated quiz per formation</p>
            <p class="text-xs text-[#252A29]/60 max-w-md mx-auto">
              The number of questions and the time allowed are calculated automatically from this formation's duration
              ({{ formation.numberOfDays }} day(s)). The AI proposes the questions — the admin reviews and validates before saving.
            </p>
            <button @click="$emit('navigate', 'quiz-validation')" class="bg-[#16756F] hover:bg-[#073F3B] text-white px-5 py-2.5 rounded-lg text-xs font-bold cursor-pointer transition-colors">
              Generate Quiz with AI
            </button>
          </div>

          <div v-else class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs p-8 text-center space-y-3">
            <p class="text-sm font-bold text-[#16756F]">✅ Quiz validated</p>
            <p class="text-xs text-[#252A29]/60">{{ formation.quiz.questions.length }} questions · {{ formation.quiz.durationMinutes }} min</p>
            <button @click="$emit('navigate', 'quiz-validation')" class="bg-[#16756F] hover:bg-[#073F3B] text-white px-5 py-2.5 rounded-lg text-xs font-bold cursor-pointer transition-colors">
              View / Edit Quiz
            </button>
          </div>
        </div>

      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import Sidebar from '../components/Sidebar.vue'

const props = defineProps({
  currentView: { type: String, default: 'formation-detail' },
  formationId: { type: [Number, String], required: true },
  formations: { type: Array, required: true },
  trainers: { type: Array, required: true }
})

const emit = defineEmits(['navigate', 'navigate-back', 'edit-formation', 'publish-formation', 'assign-trainers', 'add-session'])

const isCollapsed = ref(false)
const isMobileMenuOpen = ref(false)

const formation = computed(() => props.formations.find(f => f.id === props.formationId) || null)

// Affichage lisible des valeurs de type FACE_TO_FACE -> "Face to face"
const formatEnum = (value) => {
  if (!value) return ''
  return value.charAt(0) + value.slice(1).toLowerCase().replace(/_/g, ' ')
}

// Rend les pièces jointes accessibles : lien réel pour une URL externe,
// et blob accessible en mémoire pour un fichier réellement uploadé via le formulaire
const objectUrlCache = new WeakMap()
const getFileHref = (att) => {
  if (att.type === 'URL') return att.name
  if (att.type === 'FILE' && att.fileRef) {
    if (!objectUrlCache.has(att)) {
      objectUrlCache.set(att, URL.createObjectURL(att.fileRef))
    }
    return objectUrlCache.get(att)
  }
  return null
}

const tabs = computed(() => [
  { id: 'overview', label: 'Overview' },
  { id: 'modules', label: 'Modules', count: formation.value?.modules?.length || 0 },
  { id: 'sessions', label: 'Sessions', count: formation.value?.sessions?.length || 0 },
  { id: 'trainers', label: 'Trainers', count: assignedTrainers.value.length },
  { id: 'quiz', label: 'Quiz', count: formation.value?.quiz ? 1 : 0 }
])

const activeTab = ref('overview')

const handlePublish = () => {
  emit('publish-formation', formation.value.id)
}

// --- Trainers ---
const assignedTrainers = computed(() => {
  if (!formation.value) return []
  const ids = formation.value.assignedTrainerIds || []
  return props.trainers.filter(t => ids.includes(t.id))
})

const availableTrainers = computed(() => {
  if (!formation.value) return []
  const ids = formation.value.assignedTrainerIds || []
  return props.trainers.filter(t => t.isActive && !ids.includes(t.id))
})

const suggestedTrainers = computed(() => availableTrainers.value.slice(0, 3))
const hasOtherTrainers = computed(() => availableTrainers.value.length > 3)

const isOthersSearchOpen = ref(false)
const othersSearchQuery = ref('')

const filteredOtherTrainers = computed(() => {
  const query = othersSearchQuery.value.toLowerCase().trim()
  const rest = availableTrainers.value.slice(3)
  if (!query) return rest
  return rest.filter(t =>
    `${t.firstName} ${t.lastName}`.toLowerCase().includes(query) ||
    (t.specialty && t.specialty.toLowerCase().includes(query))
  )
})

const addTrainer = (trainerId) => {
  const current = formation.value.assignedTrainerIds || []
  emit('assign-trainers', { formationId: formation.value.id, trainerIds: [...current, trainerId] })
}

const removeTrainer = (trainerId) => {
  const current = formation.value.assignedTrainerIds || []
  emit('assign-trainers', { formationId: formation.value.id, trainerIds: current.filter(id => id !== trainerId) })
}

// --- Modules : accordéon des leçons ---
const openLessonKeys = ref(new Set())
const lessonKey = (moduleId, lessonId) => `${moduleId}-${lessonId}`
const isLessonOpen = (moduleId, lessonId) => openLessonKeys.value.has(lessonKey(moduleId, lessonId))
const toggleLesson = (moduleId, lessonId) => {
  const key = lessonKey(moduleId, lessonId)
  const next = new Set(openLessonKeys.value)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  openLessonKeys.value = next
}

// --- Sessions : accordéon + noms des formateurs assignés ---
const openSessionIds = ref(new Set())
const isSessionOpen = (sessionId) => openSessionIds.value.has(sessionId)
const toggleSession = (sessionId) => {
  const next = new Set(openSessionIds.value)
  if (next.has(sessionId)) next.delete(sessionId)
  else next.add(sessionId)
  openSessionIds.value = next
}
const sessionTrainerNames = (session) => {
  const ids = session.assignedTrainerIds || []
  return props.trainers.filter(t => ids.includes(t.id)).map(t => `${t.firstName} ${t.lastName}`)
}

// --- Sessions ---
const isAddSessionOpen = ref(false)
const sessionForm = ref({
  startDate: '',
  endDate: '',
  mode: 'FACE_TO_FACE',
  maxParticipants: ''
})

const handleAddSession = () => {
  if (!sessionForm.value.startDate || !sessionForm.value.endDate) return

  const newSession = {
    id: Date.now(),
    label: `Batch ${sessionForm.value.startDate}`,
    startDate: sessionForm.value.startDate,
    endDate: sessionForm.value.endDate,
    mode: sessionForm.value.mode,
    maxParticipants: sessionForm.value.maxParticipants,
    status: 'Planifiée',
    assignedTrainerIds: []
  }

  emit('add-session', { formationId: formation.value.id, session: newSession })

  sessionForm.value = { startDate: '', endDate: '', mode: 'FACE_TO_FACE', maxParticipants: '' }
  isAddSessionOpen.value = false
}
</script>