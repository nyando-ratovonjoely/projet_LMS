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
          <button @click="isMobileMenuOpen = true" class="lg:hidden p-2 rounded-lg text-gray-600 hover:bg-[#F8F6F0] focus:outline-none transition-colors">
            <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
          </button>
          <div class="space-y-0.5">
            <h1 class="text-base sm:text-lg font-bold text-[#073F3B] uppercase tracking-wider leading-tight">
              {{ isEditMode ? 'Edit Training' : 'Create New Training' }}
            </h1>
            <p class="hidden sm:block text-xs font-normal text-[#252A29]/60">
              Define course metadata, attach lesson documents, type, duration and structure modules
            </p>
          </div>
        </div>

        <div class="flex items-center gap-3">
          <span class="hidden sm:inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-[#D6A33A]/15 border border-[#D6A33A]/30 text-[#9E731C] text-xs font-bold">
            <span class="w-1.5 h-1.5 rounded-full bg-[#D6A33A]"></span>
            Draft
          </span>
          <button @click="$emit('navigate-back')" class="text-[#252A29]/70 hover:text-[#073F3B] px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-[#E7ECE8] hover:bg-[#F8F6F0] transition-all cursor-pointer">
            <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
            Back
          </button>
        </div>
      </header>

      <!-- Contenu principal -->
      <main class="p-6 sm:p-10 max-w-5xl w-full mx-auto space-y-6">

        <!-- SECTION 1 — BASIC INFORMATION -->
        <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs overflow-hidden">
          <button
            @click="step1Open = !step1Open"
            class="w-full flex items-center justify-between px-6 sm:px-8 py-5 hover:bg-[#F8F6F0]/60 transition-colors cursor-pointer"
          >
            <div class="flex items-center gap-3">
              <div class="w-7 h-7 rounded-lg bg-[#073F3B] text-white text-xs font-bold flex items-center justify-center flex-shrink-0">1</div>
              <div class="text-left">
                <p class="text-sm font-bold text-[#073F3B] uppercase tracking-wider">1. Basic Information</p>
                <p class="text-xs text-[#252A29]/50 mt-0.5">Course title, category, format and delivery setup</p>
              </div>
            </div>
            <svg :class="step1Open ? 'rotate-180' : ''" class="w-4 h-4 text-[#252A29]/40 transition-transform duration-200" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
            </svg>
          </button>

          <div v-show="step1Open" class="px-6 sm:px-8 pb-8 space-y-6 border-t border-[#E7ECE8]">
            <div class="grid grid-cols-1 sm:grid-cols-3 gap-4 pt-6">
              <div class="sm:col-span-2">
                <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Training Title *</label>
                <input v-model="form.title" type="text" placeholder="e.g. Accountable Intelligence Awareness"
                  class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
              <div>
                <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Category *</label>
                <select v-model="form.category" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
                  <option value="">-- Select --</option>
                  <option>Sales</option>
                  <option>Technical</option>
                  <option>Leadership</option>
                  <option>Project Management</option>
                  <option>AI & Data</option>
                  <option>Compliance</option>
                </select>
              </div>
            </div>

            <div class="grid grid-cols-2 sm:grid-cols-5 gap-4">
              <div>
                <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Days *</label>
                <input v-model="form.numberOfDays" type="number" step="0.1" min="0.1" placeholder="e.g. 0.5"
                  class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
              <div>
                <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Mode *</label>
                <select v-model="form.mode" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
                  <option value="">-- Select --</option>
                  <option value="FACE_TO_FACE">Face-to-Face</option>
                  <option value="VIRTUAL">Virtual</option>
                  <option value="HYBRID">Hybrid</option>
                  <option value="ELEARNING">E-Learning</option>
                </select>
              </div>
              <div>
                <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Level *</label>
                <select v-model="form.level" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
                  <option value="">-- Select --</option>
                  <option value="BEGINNER">Beginner</option>
                  <option value="INTERMEDIATE">Intermediate</option>
                  <option value="ADVANCED">Advanced</option>
                  <option value="EXPERT">Expert</option>
                </select>
              </div>
              <div>
                <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Provider *</label>
                <select v-model="form.provider" class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
                  <option value="INTERNAL">Internal</option>
                  <option value="EXTERNAL">External</option>
                </select>
              </div>
              <div>
                <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Max Seats</label>
                <input v-model="form.maxParticipants" type="number" min="1" placeholder="e.g. 20"
                  class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none"/>
              </div>
            </div>
          </div>
        </div>

        <!-- SECTION 2 — PEDAGOGICAL DETAILS & TARGET AUDIENCE -->
        <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs overflow-hidden">
          <button
            @click="step2Open = !step2Open"
            class="w-full flex items-center justify-between px-6 sm:px-8 py-5 hover:bg-[#F8F6F0]/60 transition-colors cursor-pointer"
          >
            <div class="flex items-center gap-3">
              <div class="w-7 h-7 rounded-lg bg-[#073F3B] text-white text-xs font-bold flex items-center justify-center flex-shrink-0">2</div>
              <div class="text-left">
                <p class="text-sm font-bold text-[#073F3B] uppercase tracking-wider">2. Pedagogical Details & Target Audience</p>
                <p class="text-xs text-[#252A29]/50 mt-0.5">Outlines, outcomes, competencies and audience selection</p>
              </div>
            </div>
            <svg :class="step2Open ? 'rotate-180' : ''" class="w-4 h-4 text-[#252A29]/40 transition-transform duration-200" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
            </svg>
          </button>

          <div v-show="step2Open" class="px-6 sm:px-8 pb-8 space-y-6 border-t border-[#E7ECE8]">
            
            <!-- TARGET POPULATION -->
            <div class="pt-6">
              <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-2">
                Target Population (Select or Drag roles into the container)
              </label>
              
              <div 
                @dragover.prevent 
                @drop="handleDropSelected"
                class="min-h-[60px] p-3 rounded-xl border-2 border-dashed border-[#16756F]/40 bg-[#16756F]/5 flex flex-wrap gap-2 items-center transition-all"
              >
                <span v-if="form.targetPopulation.length === 0" class="text-xs text-[#252A29]/40 italic">
                  Drag roles here or click from below to add to target audience...
                </span>

                <div 
                  v-for="role in form.targetPopulation" 
                  :key="role"
                  draggable="true"
                  @dragstart="handleDragStart(role)"
                  class="bg-[#073F3B] text-white text-xs font-semibold px-3 py-1.5 rounded-lg flex items-center gap-2 shadow-xs cursor-grab active:cursor-grabbing"
                >
                  <span>{{ role }}</span>
                  <button type="button" @click="removeTargetRole(role)" class="text-white/60 hover:text-white cursor-pointer">&times;</button>
                </div>
              </div>

              <div class="mt-3">
                <p class="text-[11px] font-bold text-[#252A29]/50 uppercase tracking-wider mb-1.5">Available Roles:</p>
                <div class="flex flex-wrap gap-2">
                  <button 
                    v-for="role in availableRoles" 
                    :key="role"
                    type="button"
                    draggable="true"
                    @dragstart="handleDragStart(role)"
                    @click="selectTargetRole(role)"
                    class="bg-[#F8F6F0] hover:bg-[#E7ECE8] text-[#073F3B] border border-[#E7ECE8] text-xs font-medium px-2.5 py-1 rounded-md transition-all cursor-pointer flex items-center gap-1"
                  >
                    <span>+</span> {{ role }}
                  </button>
                </div>
              </div>
            </div>

            <!-- Description -->
            <div>
              <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Description</label>
              <textarea v-model="form.description" rows="2" placeholder="Short description of this training..."
                class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none resize-none"/>
            </div>

            <!-- Training Outline + Outcomes -->
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Training Outline</label>
                <textarea v-model="form.outline" rows="4" placeholder="• Introduction&#10;• Key concepts&#10;• Case studies"
                  class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none resize-none"/>
              </div>
              <div>
                <label class="block text-xs font-bold text-[#073F3B] uppercase tracking-wider mb-1">Training Outcomes</label>
                <textarea v-model="form.outcomes" rows="4" placeholder="• Identify key concepts&#10;• Apply framework"
                  class="w-full border border-[#E7ECE8] rounded-lg p-3 text-xs text-[#252A29] focus:ring-2 focus:ring-[#16756F] focus:outline-none resize-none"/>
              </div>
            </div>

            <!-- Compétences liées -->
            <div class="border-t border-[#E7ECE8] pt-4">
              <div class="flex items-center justify-between mb-3">
                <p class="text-xs font-bold text-[#073F3B] uppercase tracking-wider">Linked Competencies</p>
                <button type="button" @click="addCompetency" class="text-xs font-bold text-[#16756F] hover:underline cursor-pointer flex items-center gap-1">
                  <svg class="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"/></svg>
                  Add Competency
                </button>
              </div>

              <div v-for="(comp, ci) in form.competencies" :key="ci" class="flex items-center gap-3 mb-2">
                <select v-model="comp.name" class="flex-1 border border-[#E7ECE8] rounded-lg p-2.5 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
                  <option value="">-- Competency --</option>
                  <option>Business Acumen</option>
                  <option>Leadership</option>
                  <option>AI Driven</option>
                  <option>AI Solution Architect</option>
                  <option>Project Management</option>
                  <option>Technical Expertise</option>
                </select>
                <select v-model="comp.level" class="w-36 border border-[#E7ECE8] rounded-lg p-2.5 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
                  <option value="">-- Level --</option>
                  <option value="BASIC">Basic</option>
                  <option value="INTERMEDIATE">Intermediate</option>
                  <option value="ADVANCED">Advanced</option>
                  <option value="EXPERT">Expert</option>
                </select>
                <button type="button" @click="removeCompetency(ci)" class="text-[#D9684A] hover:opacity-80 p-1 cursor-pointer flex-shrink-0">
                  <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12"/></svg>
                </button>
              </div>
            </div>

          </div>
        </div>

        <!-- ==============================================================
             SECTION 3 — MODULES & LEÇONS (SUPPORTS + TYPE & DURÉE)
        =============================================================== -->
        <div class="bg-white rounded-xl border border-[#E7ECE8] shadow-xs overflow-hidden">
          <button
            @click="step3Open = !step3Open"
            class="w-full flex items-center justify-between px-6 sm:px-8 py-5 hover:bg-[#F8F6F0]/60 transition-colors cursor-pointer"
          >
            <div class="flex items-center gap-3">
              <div class="w-7 h-7 rounded-lg bg-[#073F3B] text-white text-xs font-bold flex items-center justify-center flex-shrink-0">3</div>
              <div class="text-left">
                <p class="text-sm font-bold text-[#073F3B] uppercase tracking-wider">3. Modules & Lessons (Attachments, Type & Duration)</p>
                <p class="text-xs text-[#252A29]/50 mt-0.5">
                  {{ form.modules.length }} module{{ form.modules.length !== 1 ? 's' : '' }} ·
                  {{ totalLessons }} lesson{{ totalLessons !== 1 ? 's' : '' }}
                </p>
              </div>
            </div>
            <svg :class="step3Open ? 'rotate-180' : ''" class="w-4 h-4 text-[#252A29]/40 transition-transform duration-200" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
            </svg>
          </button>

          <div v-show="step3Open" class="border-t border-[#E7ECE8]">
            <div v-for="(mod, mi) in form.modules" :key="mod.id" class="border-b border-[#E7ECE8] last:border-b-0">
              
              <!-- Header Module -->
              <div class="flex items-center gap-3 px-6 sm:px-8 py-4 bg-[#F8F6F0]">
                <span class="w-6 h-6 rounded-md bg-[#073F3B] text-white text-[10px] font-bold flex items-center justify-center flex-shrink-0">
                  {{ mi + 1 }}
                </span>
                <input
                  v-model="mod.title"
                  type="text"
                  placeholder="Module title..."
                  class="flex-1 bg-transparent border-0 border-b border-dashed border-[#252A29]/30 focus:border-[#16756F] focus:outline-none text-sm font-semibold text-[#073F3B] py-0.5"
                />
                <button type="button" @click="addLesson(mi)" class="text-[10px] font-bold text-[#16756F] hover:underline cursor-pointer flex items-center gap-1">
                  + Add Lesson
                </button>
                <button type="button" @click="removeModule(mi)" class="p-1 text-[#D9684A] cursor-pointer">
                  <svg class="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16"/></svg>
                </button>
              </div>

              <!-- Liste des Leçons -->
              <div v-for="(lesson, li) in mod.lessons" :key="lesson.id" class="border-t border-[#E7ECE8]/80">
                <div class="flex items-center gap-3 px-8 sm:px-12 py-3 bg-white">
                  <span class="text-[10px] font-bold text-[#252A29]/50 w-10 flex-shrink-0">
                    {{ mi + 1 }}.{{ li + 1 }}
                  </span>

                  <!-- Titre de la Leçon -->
                  <input
                    v-model="lesson.title"
                    type="text"
                    placeholder="Lesson title..."
                    class="flex-1 bg-transparent border-b border-gray-200 text-xs font-semibold py-1 focus:outline-none focus:border-[#16756F]"
                  />

                  <button 
                    type="button" 
                    @click="lesson.expanded = !lesson.expanded"
                    class="text-[11px] font-bold text-[#16756F] hover:underline cursor-pointer flex items-center gap-1"
                  >
                    {{ lesson.expanded ? 'Collapse' : 'Configure Type, Duration & Attachments' }}
                    <svg :class="lesson.expanded ? 'rotate-180' : ''" class="w-3 h-3 transition-transform" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/>
                    </svg>
                  </button>

                  <button type="button" @click="removeLesson(mi, li)" class="text-[#D9684A] text-xs font-bold cursor-pointer hover:opacity-80 px-1">&times;</button>
                </div>

                <!-- CONTENU DÉPLIÉ DE LA LEÇON : TYPE, DURÉE ET SUPPORTS -->
                <div v-if="lesson.expanded" class="px-8 sm:px-16 pb-5 pt-3 space-y-4 bg-[#F8F6F0]/30 border-t border-[#E7ECE8]/40">
                  
                  <!-- CONSERVATION DU TYPE ET DE LA DURÉE EN MINUTES -->
                  <div class="grid grid-cols-1 sm:grid-cols-2 gap-4 bg-white p-4 rounded-xl border border-[#E7ECE8] shadow-xs">
                    <div>
                      <label class="block text-[10px] font-bold text-[#252A29]/60 uppercase tracking-wider mb-1">
                        Lesson Type *
                      </label>
                      <select v-model="lesson.type" class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none">
                        <option value="THEORY">Theory</option>
                        <option value="PRACTICE">Practice</option>
                        <option value="CASE_STUDY">Case Study</option>
                        <option value="EXERCISE">Exercise</option>
                        <option value="VIDEO">Video</option>
                      </select>
                    </div>

                    <div>
                      <label class="block text-[10px] font-bold text-[#252A29]/60 uppercase tracking-wider mb-1">
                        Estimated Duration (minutes) *
                      </label>
                      <input 
                        v-model="lesson.duration" 
                        type="number" 
                        min="5" 
                        step="5" 
                        placeholder="e.g. 30"
                        class="w-full border border-[#E7ECE8] rounded-lg p-2.5 text-xs text-[#252A29] bg-white focus:ring-2 focus:ring-[#16756F] focus:outline-none"
                      />
                    </div>
                  </div>

                  <!-- GESTION EXCLUSIVE DES SUPPORTS / PIÈCES JOINTES -->
                  <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <!-- OPTION A: UPLOAD DE FICHIER (PPTX, PDF, Word, Excel) -->
                    <div class="bg-white p-4 rounded-xl border border-[#E7ECE8] shadow-xs space-y-2">
                      <label class="block text-[11px] font-bold text-[#073F3B] uppercase">
                        Upload Document Support (PPTX, PDF, DOCX, XLSX)
                      </label>
                      <input 
                        type="file" 
                        accept=".pdf,.pptx,.ppt,.docx,.doc,.xlsx,.xls"
                        @change="handleFileUpload($event, mi, li)"
                        class="block w-full text-xs text-[#252A29] file:mr-3 file:py-2 file:px-3 file:rounded-md file:border-0 file:text-xs file:font-semibold file:bg-[#16756F]/10 file:text-[#16756F] hover:file:bg-[#16756F]/20 cursor-pointer"
                      />
                    </div>

                    <!-- OPTION B: AJOUT D'UN LIEN EXTERNE -->
                    <div class="bg-white p-4 rounded-xl border border-[#E7ECE8] shadow-xs space-y-2">
                      <label class="block text-[11px] font-bold text-[#073F3B] uppercase">
                        Add External Link (Video / Web Resource)
                      </label>
                      <div class="flex gap-2">
                        <input 
                          v-model="lesson.newExternalLink" 
                          type="url" 
                          placeholder="https://..." 
                          class="flex-1 border border-[#E7ECE8] rounded-lg px-3 py-1.5 text-xs focus:ring-2 focus:ring-[#16756F] focus:outline-none"
                        />
                        <button 
                          type="button" 
                          @click="addExternalLink(mi, li)"
                          class="bg-[#16756F] text-white text-xs font-bold px-3 py-1.5 rounded-lg hover:bg-[#073F3B] transition-colors cursor-pointer"
                        >
                          Add Link
                        </button>
                      </div>
                    </div>
                  </div>

                  <!-- LISTE DES SUPPORTS RATTACHÉS À LA LEÇON -->
                  <div>
                    <p class="text-[10px] font-bold text-[#252A29]/60 uppercase tracking-wider mb-2">Attached Supports / Resources:</p>
                    
                    <div v-if="lesson.attachments.length === 0" class="text-xs text-[#252A29]/40 italic">
                      No document or external link attached to this lesson yet.
                    </div>

                    <div class="flex flex-wrap gap-2">
                      <div 
                        v-for="(att, ai) in lesson.attachments" 
                        :key="ai"
                        class="bg-white border border-[#E7ECE8] text-[#073F3B] text-xs font-medium px-3 py-2 rounded-lg flex items-center gap-2 shadow-xs"
                      >
                        <span v-if="att.type === 'FILE'">📄</span>
                        <span v-else>🔗</span>

                        <div class="max-w-[200px] truncate">
                          <p class="font-bold truncate text-[11px]">{{ att.name }}</p>
                          <p class="text-[9px] text-[#252A29]/50 uppercase">{{ att.extension || 'URL' }}</p>
                        </div>

                        <button type="button" @click="removeAttachment(mi, li, ai)" class="text-[#D9684A] font-bold text-sm hover:opacity-80 ml-1 cursor-pointer">&times;</button>
                      </div>
                    </div>
                  </div>

                </div>

              </div>
            </div>

            <div class="px-6 sm:px-8 py-5">
              <button type="button" @click="addModule"
                class="flex items-center gap-2 text-xs font-bold text-[#073F3B] border border-dashed border-[#073F3B]/30 hover:border-[#073F3B] hover:bg-[#F8F6F0] rounded-lg px-4 py-3 transition-all cursor-pointer w-full justify-center">
                + Add Module
              </button>
            </div>
          </div>
        </div>

        <!-- Actions -->
        <div class="flex items-center justify-between pt-2 pb-8">
          <button type="button" @click="$emit('navigate-back')" class="px-6 py-3 text-xs font-semibold text-[#252A29]/60 hover:bg-[#F8F6F0] rounded-lg cursor-pointer">
            Cancel
          </button>
          <div class="flex items-center gap-3">
            <button type="button" @click="handleSubmit" class="bg-[#16756F] hover:bg-[#073F3B] text-white px-8 py-3 rounded-lg text-xs font-bold shadow-xs cursor-pointer">
              {{ isEditMode ? 'Update Training' : 'Create Training' }}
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
  currentView: { type: String, default: 'formation-form' },
  formationToEdit: { type: Object, default: null }
})

const emit = defineEmits(['navigate-back', 'navigate', 'save-formation'])

const isCollapsed = ref(false)
const isMobileMenuOpen = ref(false)
const isEditMode = computed(() => !!props.formationToEdit)

const step1Open = ref(true)
const step2Open = ref(true)
const step3Open = ref(true)

const allRolesReference = [
  'F0_Consultant Newbies',
  'F-1_Consultant Newbies',
  'G0_Consultant 1st yr Newbies',
  'G1_Consultant 2nd yr',
  'G2_Consultant 3rd yr',
  'G3_Confirmed 1st yr & 2nd year',
  'G4_Confirmed 3rd yr',
  'G5_Senior',
  'G6_Senior',
  'G7_Senior',
  'G8_Associate Manager',
  'G9_Managing',
  'G10_Partner',
  'G11_Pole Service',
  'Promoted',
  'All'
]

const form = ref({
  title: '',
  category: '',
  numberOfDays: '',
  mode: '',
  level: '',
  provider: 'INTERNAL',
  maxParticipants: '',
  targetPopulation: ['Junior Consultants'],
  description: '',
  outline: '',
  outcomes: '',
  competencies: [{ name: 'Business Acumen', level: 'INTERMEDIATE' }],
  modules: [
    {
      id: 1,
      title: 'Introduction Module',
      lessons: [
        { 
          id: 1, 
          title: 'Overview & Slides', 
          type: 'THEORY',
          duration: 30,
          expanded: true,
          newExternalLink: '',
          attachments: [
            { name: 'Introduction_Slides.pptx', type: 'FILE', extension: 'PPTX' }
          ]
        }
      ]
    }
  ]
})

// Target Population
const availableRoles = computed(() => {
  return allRolesReference.filter(r => !form.value.targetPopulation.includes(r))
})

const draggedRole = ref(null)
const handleDragStart = (role) => { draggedRole.value = role }
const handleDropSelected = () => {
  if (draggedRole.value && !form.value.targetPopulation.includes(draggedRole.value)) {
    form.value.targetPopulation.push(draggedRole.value)
  }
  draggedRole.value = null
}
const selectTargetRole = (role) => {
  if (!form.value.targetPopulation.includes(role)) form.value.targetPopulation.push(role)
}
const removeTargetRole = (role) => {
  form.value.targetPopulation = form.value.targetPopulation.filter(r => r !== role)
}

// Helpers
const totalLessons = computed(() => form.value.modules.reduce((acc, m) => acc + m.lessons.length, 0))
const addCompetency = () => form.value.competencies.push({ name: '', level: '' })
const removeCompetency = (i) => form.value.competencies.splice(i, 1)

const addModule = () => form.value.modules.push({ id: Date.now(), title: '', lessons: [] })
const removeModule = (i) => form.value.modules.splice(i, 1)

const addLesson = (mi) => {
  form.value.modules[mi].lessons.push({ 
    id: Date.now(), 
    title: '', 
    type: 'THEORY',
    duration: 30,
    expanded: true,
    newExternalLink: '',
    attachments: []
  })
}
const removeLesson = (mi, li) => form.value.modules[mi].lessons.splice(li, 1)

// UPLOAD ET GESTION DES SUPPORTS PAR LEÇON
const handleFileUpload = (event, mi, li) => {
  const file = event.target.files[0]
  if (file) {
    const ext = file.name.split('.').pop().toUpperCase()
    form.value.modules[mi].lessons[li].attachments.push({
      name: file.name,
      type: 'FILE',
      extension: ext,
      fileRef: file
    })
    event.target.value = ''
  }
}

const addExternalLink = (mi, li) => {
  const lesson = form.value.modules[mi].lessons[li]
  if (lesson.newExternalLink && lesson.newExternalLink.trim()) {
    lesson.attachments.push({
      name: lesson.newExternalLink,
      type: 'URL',
      extension: 'LINK'
    })
    lesson.newExternalLink = ''
  }
}

const removeAttachment = (mi, li, ai) => {
  form.value.modules[mi].lessons[li].attachments.splice(ai, 1)
}

const handleSubmit = () => {
  emit('save-formation', { ...form.value, id: Date.now() })
  emit('navigate-back')
}
</script>