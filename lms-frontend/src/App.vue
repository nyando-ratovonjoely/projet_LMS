<template>
  <div class="flex h-screen bg-[#F8F6F0]">

    <!-- Vue 1: Inscription Formateur -->
    <AddTrainerPage 
      v-if="currentView === 'add-trainer'" 
      :current-view="currentView"
      @navigate-back="currentView = 'directory'"
      @navigate="handleNavigate"
      @add-trainer="handleAddTrainer"
    />

    <!-- Vue 2: Formulaire de Création / Édition de Formation -->
    <FormationForm 
      v-else-if="currentView === 'formation-form'"
      :current-view="currentView"
      :formation-to-edit="selectedFormationToEdit"
      @navigate="handleNavigate"
      @navigate-back="currentView = 'formation-list'"
      @save-formation="handleSaveFormation"
    />

    <!-- Vue 3: Catalogue des Formations -->
    <FormationList 
      v-else-if="currentView === 'formation-list'"
      :formations="formationsList"
      :current-view="currentView"
      @navigate="handleNavigate"
      @edit-formation="handleEditFormation"
      @view-formation="handleViewFormation"
      @publish-formation="handlePublishFormation"
      @duplicate-formation="handleDuplicateFormation"
    />

    <!-- Vue 4: Détail d'une Formation (Modules / Sessions / Trainers / Quiz) -->
    <FormationDetail
      v-else-if="currentView === 'formation-detail'"
      :formation-id="selectedFormationId"
      :formations="formationsList"
      :trainers="trainersList"
      :current-view="currentView"
      @navigate="handleNavigate"
      @navigate-back="currentView = 'formation-list'"
      @edit-formation="handleEditFormation"
      @publish-formation="handlePublishFormation"
      @assign-trainers="handleAssignTrainers"
      @add-session="handleAddSession"
      @save-quiz="handleSaveQuiz"
    />

    <!-- Vue 5: Liste des Entreprises Partenaires -->
    <CompanyList
      v-else-if="currentView === 'company-list'"
      :companies="companiesList"
      :current-view="currentView"
      @navigate="handleNavigate"
      @save-company="handleSaveCompany"
      @delete-company="handleDeleteCompany"
    />

    <!-- Vue 6: Liste globale des Sessions -->
    <SessionList
      v-else-if="currentView === 'session-list'"
      :formations="formationsList"
      :trainers="trainersList"
      :current-view="currentView"
      @navigate="handleNavigate"
      @view-formation="handleViewFormation"
    />

    <!-- Vue 7: Création d'une Session -->
    <SessionForm
      v-else-if="currentView === 'session-form'"
      :formations="formationsList"
      :trainers="trainersList"
      :current-view="currentView"
      @navigate="handleNavigate"
      @navigate-back="currentView = 'session-list'"
      @create-session="handleAddSession"
    />

    <!-- Vue 8: Création d'un Learning Path -->
    <LearningPathForm
      v-else-if="currentView === 'learning-path-form'"
      :formations="formationsList"
      :current-view="currentView"
      @navigate="handleNavigate"
      @navigate-back="currentView = 'learning-path-list'"
      @create-learning-path="handleCreateLearningPath"
    />

    <!-- Vue 9: Liste des Learning Paths -->
    <LearningPathList
      v-else-if="currentView === 'learning-path-list'"
      :paths="learningPathsList"
      :formations="formationsList"
      :current-view="currentView"
      @navigate="handleNavigate"
      @view-formation="handleViewFormation"
      @delete-learning-path="handleDeleteLearningPath"
    />

    <!-- Vue 10: Dashboard Admin -->
    <Dashboard
      v-else-if="currentView === 'dashboard'"
      :formations="formationsList"
      :trainers="trainersList"
      :companies="companiesList"
      :learning-paths="learningPathsList"
      :current-view="currentView"
      @navigate="handleNavigate"
      @view-formation="handleViewFormation"
    />

    <!-- Vue 11: Validation du Quiz IA -->
    <QuizValidation
      v-else-if="currentView === 'quiz-validation'"
      :formation-id="selectedFormationId"
      :formations="formationsList"
      :current-view="currentView"
      @navigate="handleNavigate"
      @navigate-back="currentView = 'formation-detail'"
      @save-quiz="handleSaveQuiz"
    />

    <!-- Vue 12 (Default): Répertoire des Formateurs -->
    <TrainerManagementView 
      v-else 
      :trainers="trainersList"
      :current-view="currentView"
      @open-add-page="currentView = 'add-trainer'"
      @navigate="handleNavigate"
    />

  </div>
</template>

<script setup>
import { ref } from 'vue'
import TrainerManagementView from './views/TrainerManagementView.vue'
import AddTrainerPage from './views/AddTrainerPage.vue'
import FormationForm from './views/FormationForm.vue'
import FormationList from './views/FormationList.vue'
import FormationDetail from './views/FormationDetail.vue' // <-- AJOUT IMPORT
import CompanyList from './views/CompanyList.vue'
import SessionList from './views/SessionList.vue' // <-- AJOUT IMPORT
import SessionForm from './views/SessionForm.vue' // <-- AJOUT IMPORT
import LearningPathForm from './views/LearningPathForm.vue' // <-- AJOUT IMPORT
import LearningPathList from './views/LearningPathList.vue' // <-- AJOUT IMPORT
import Dashboard from './views/Dashboard.vue' // <-- AJOUT IMPORT
import QuizValidation from './views/QuizValidation.vue' // <-- AJOUT IMPORT

const currentView = ref('directory')
const selectedFormationToEdit = ref(null)
const selectedFormationId = ref(null) // <-- AJOUT ÉTAT DÉTAIL FORMATION

const trainersList = ref([
  { id: 1, firstName: 'Fatima', lastName: 'Al-Hassan', email: 'fatima.alhassan@spoonconsulting.com', companyName: 'Spoon Consulting', specialty: 'Salesforce & AI', trainerTypeId: 1, trainerTypeCode: 'INTERNAL', trainerTypeLabel: 'Internal Staff', isActive: true },
  { id: 2, firstName: 'Jean-Marc', lastName: 'Rousseau', email: 'jm.rousseau@external-experts.com', companyName: 'Tech Advisory Ltd', specialty: 'Java Spring Boot', trainerTypeId: 2, trainerTypeCode: 'EXTERNAL', trainerTypeLabel: 'External Vendor', isActive: true },
  { id: 3, firstName: 'Anish', lastName: 'Ramgoolam', email: 'anish.ramgoolam@spoonconsulting.com', companyName: 'Spoon Consulting', specialty: 'Salesforce Marketing Cloud', trainerTypeId: 1, trainerTypeCode: 'INTERNAL', trainerTypeLabel: 'Internal Staff', isActive: true },
  { id: 4, firstName: 'Sophie', lastName: 'Bernard', email: 'sophie.bernard@cloudpartners.fr', companyName: 'Cloud Partners France', specialty: 'AWS & DevOps', trainerTypeId: 2, trainerTypeCode: 'EXTERNAL', trainerTypeLabel: 'External Vendor', isActive: true },
  { id: 5, firstName: 'Priya', lastName: 'Naidoo', email: 'priya.naidoo@spoonconsulting.com', companyName: 'Spoon Consulting', specialty: 'Change Management', trainerTypeId: 1, trainerTypeCode: 'INTERNAL', trainerTypeLabel: 'Internal Staff', isActive: true }
])

const companiesList = ref([
  { id: 1, name: 'Tech Advisory Ltd', email: 'contact@techadvisory.mu', phone: '+230 4 12 345 67', country: 'Mauritius', address: 'Ebene Cybercity, Mauritius', brief: 'Cabinet de conseil technique spécialisé en cloud et cybersécurité.', brn: 'C12345678', tan: '20012345', isActive: true },
  { id: 2, name: 'Data Insights Corp', email: 'info@datainsights.mg', phone: '+261 20 22 123 45', country: 'Madagascar', address: 'Antananarivo, Madagascar', brief: 'Société spécialisée en analyse de données et business intelligence.', nif: '3001234567', stat: '62091112024000123', isActive: true },
  { id: 3, name: 'Cloud Partners Madagascar', email: 'sales@cloudpartners.mg', phone: '+261 20 22 987 65', country: 'Madagascar', address: 'Antananarivo, Madagascar', brief: 'Fournisseur de solutions cloud et infrastructure pour PME.', nif: '3009876543', stat: '62091112024000456', isActive: true },
  { id: 4, name: 'Atlas Formation Group', email: 'contact@atlasformation.fr', phone: '+33 1 45 67 89 10', country: 'France', address: 'Paris, France', brief: 'Organisme de formation professionnelle en management.', taxId: 'FR84392000123', isActive: false }
])

// <-- AJOUT ÉTAT FORMATIONS (levé depuis FormationList, enrichi de modules/sessions/assignedTrainerIds)
const formationsList = ref([
  {
    id: 1,
    title: 'Accountable Intelligence Awareness & Governance',
    category: 'AI & Data',
    numberOfDays: 1,
    status: 'PUBLISHED',
    targetPopulation: ['G0_Consultant 1st yr Newbies', 'G9_Managing'],
    description: 'Master ethical AI principles, privacy framework regulations, and LLM prompt architecture within Spoon Consulting projects.',
    mode: 'FACE_TO_FACE',
    level: 'BEGINNER',
    provider: 'INTERNAL',
    maxParticipants: 20,
    outline: '• Introduction to decision-making and cognitive biases\n• How biases silently shape strategy, projects and daily choices\n• Recognising the most common cognitive biases\n• Applying disciplined decision-making to consulting situations',
    outcomes: '• Identify common cognitive biases affecting daily decisions\n• Analyse how biases influence strategy, projects and interactions\n• Apply a structured framework to validate or challenge intuition',
    competencies: [
      { name: 'AI Driven', level: 'BASIC' },
      { name: 'Business Acumen', level: 'INTERMEDIATE' }
    ],
    modules: [
      {
        id: 1,
        title: 'Introduction to AI Ethics',
        lessons: [
          { id: 1, title: 'Overview & Slides', type: 'THEORY', duration: 30, attachments: [{ name: 'Intro_AI_Ethics.pptx', type: 'FILE', extension: 'PPTX' }] },
          { id: 2, title: 'Case Study Discussion', type: 'CASE_STUDY', duration: 45, attachments: [] }
        ]
      }
    ],
    assignedTrainerIds: [1],
    sessions: [
      { id: 1, label: 'Batch 2026-06-10', startDate: '2026-06-10', endDate: '2026-06-10', mode: 'FACE_TO_FACE', maxParticipants: 20, status: 'Completed', assignedTrainerIds: [1] }
    ]
  },
  {
    id: 2,
    title: 'Salesforce Marketing Cloud Developer Certification',
    category: 'Technical',
    numberOfDays: 3,
    status: 'DRAFT',
    targetPopulation: ['G5_Senior', 'G8_Associate Manager'],
    description: 'Deep dive into AmpScript, Data Extensions, and Journey Builder configuration for Enterprise implementations.',
    mode: 'VIRTUAL',
    level: 'ADVANCED',
    provider: 'EXTERNAL',
    maxParticipants: 15,
    outline: '• AmpScript fundamentals\n• Data Extensions design\n• Journey Builder configuration\n• Enterprise integration patterns',
    outcomes: '• Build AmpScript scripts for personalization\n• Design scalable Data Extensions\n• Configure multi-step Journeys',
    competencies: [
      { name: 'Technical Expertise', level: 'ADVANCED' }
    ],
    modules: [],
    assignedTrainerIds: [],
    sessions: []
  },
  {
    id: 3,
    title: 'Agile Project Leadership & Client Communication',
    category: 'Leadership',
    numberOfDays: 2,
    status: 'PUBLISHED',
    targetPopulation: ['G9_Managing'],
    description: 'Enhance steering committee management, conflict resolution, and agile deliverable tracking.',
    mode: 'HYBRID',
    level: 'INTERMEDIATE',
    provider: 'INTERNAL',
    maxParticipants: 25,
    outline: '• Agile & Scrum fundamentals\n• Steering committee management\n• Conflict resolution techniques\n• Deliverable tracking',
    outcomes: '• Lead steering committees effectively\n• Resolve team conflicts constructively\n• Track agile deliverables with confidence',
    competencies: [
      { name: 'Leadership', level: 'INTERMEDIATE' },
      { name: 'Project Management', level: 'ADVANCED' }
    ],
    modules: [
      {
        id: 1,
        title: 'Agile Fundamentals',
        lessons: [
          { id: 1, title: 'Scrum & Kanban Overview', type: 'THEORY', duration: 40, attachments: [{ name: 'Agile_Basics.pdf', type: 'FILE', extension: 'PDF' }] }
        ]
      }
    ],
    assignedTrainerIds: [3],
    sessions: [
      { id: 1, label: 'Batch 2026-07-05', startDate: '2026-07-05', endDate: '2026-07-06', mode: 'HYBRID', maxParticipants: 15, status: 'Planifiée', assignedTrainerIds: [3] }
    ]
  }
])

// <-- AJOUT ÉTAT LEARNING PATHS (rempli via le formulaire ; page liste à construire ensuite)
const learningPathsList = ref([])

const handleCreateLearningPath = (pathData) => {
  learningPathsList.value.unshift(pathData)
}

const handleDeleteLearningPath = (pathId) => {
  learningPathsList.value = learningPathsList.value.filter(p => p.id !== pathId)
}

const handleNavigate = (targetView) => {
  if (targetView === 'formation-form') {
    selectedFormationToEdit.value = null // Réinitialise pour une nouvelle création
  }
  currentView.value = targetView
}

const handleAddTrainer = (newTrainer) => {
  trainersList.value.unshift(newTrainer)
}

const handleEditFormation = (formation) => {
  selectedFormationToEdit.value = formation
  currentView.value = 'formation-form'
}

const handleSaveFormation = (formationData) => {
  console.log('Formation enregistrée:', formationData)
  currentView.value = 'formation-list'
}

// <-- AJOUT DES HANDLERS FORMATION (détail, publication, duplication, attribution, session)
const handleViewFormation = (formation) => {
  selectedFormationId.value = formation.id
  currentView.value = 'formation-detail'
}

const handlePublishFormation = (formationId) => {
  const formation = formationsList.value.find(f => f.id === formationId)
  if (formation) formation.status = 'PUBLISHED'
}

const handleDuplicateFormation = (formation) => {
  const clone = {
    ...formation,
    id: Date.now(),
    title: `${formation.title} (Copy)`,
    status: 'DRAFT',
    assignedTrainerIds: [],
    sessions: []
  }
  formationsList.value.unshift(clone)
}

const handleAssignTrainers = ({ formationId, trainerIds }) => {
  const formation = formationsList.value.find(f => f.id === formationId)
  if (formation) formation.assignedTrainerIds = trainerIds
}

const handleAddSession = ({ formationId, session }) => {
  const formation = formationsList.value.find(f => f.id === formationId)
  if (formation) {
    if (!formation.sessions) formation.sessions = []
    formation.sessions.push(session)
  }
}

const handleSaveQuiz = ({ formationId, quiz }) => {
  const formation = formationsList.value.find(f => f.id === formationId)
  if (formation) formation.quiz = quiz
}

// <-- HANDLERS ENTREPRISES
const handleSaveCompany = (companyData) => {
  const index = companiesList.value.findIndex(c => c.id === companyData.id)
  if (index !== -1) {
    companiesList.value[index] = { ...companiesList.value[index], ...companyData }
  } else {
    companiesList.value.unshift(companyData)
  }
}

const handleDeleteCompany = (companyId) => {
  companiesList.value = companiesList.value.filter(c => c.id !== companyId)
}
</script>