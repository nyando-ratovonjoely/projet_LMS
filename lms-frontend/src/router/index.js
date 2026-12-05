import { createRouter, createWebHistory } from 'vue-router'
import { loadCurrentAdmin } from '../services/authService'

const routes = [
  { path: '/', redirect: '/dashboard' },

  // Seule page accessible sans être connecté
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue'), meta: { public: true } },

  { path: '/dashboard', name: 'dashboard', component: () => import('../views/DashboardView.vue') },

  { path: '/trainers', name: 'trainer-list', component: () => import('../views/trainers/TrainerListView.vue') },
  { path: '/trainers/new', name: 'trainer-create', component: () => import('../views/trainers/TrainerFormView.vue') },
  { path: '/trainers/:id/edit', name: 'trainer-edit', component: () => import('../views/trainers/TrainerFormView.vue') },
  // Fiche d'un formateur ("/trainers/new" reste prioritaire : un chemin exact passe avant ":id")
  { path: '/trainers/:id', name: 'trainer-detail', component: () => import('../views/trainers/TrainerDetailView.vue'), props: true },
  
  { path: '/companies', name: 'company-list', component: () => import('../views/companies/CompanyListView.vue') },
  { path: '/companies/new', name: 'company-create', component: () => import('../views/companies/CompanyFormView.vue') },
  { path: '/companies/:id/edit', name: 'company-edit', component: () => import('../views/companies/CompanyFormView.vue'), props: true },

  { path: '/formations', name: 'formation-list', component: () => import('../views/formations/FormationListView.vue') },
  { path: '/formations/new', name: 'formation-create', component: () => import('../views/formations/FormationFormView.vue') },
  { path: '/formations/:id/edit', name: 'formation-edit', component: () => import('../views/formations/FormationFormView.vue'), props: true },
  { path: '/formations/:id/quiz-validation', name: 'formation-quiz-validation', component: () => import('../views/formations/QuizValidationView.vue'), props: true },
  { path: '/formations/:id', name: 'formation-detail', component: () => import('../views/formations/FormationDetailView.vue'), props: true },

  { path: '/sessions', name: 'session-list', component: () => import('../views/sessions/SessionListView.vue') },
  { path: '/sessions/new', name: 'session-create', component: () => import('../views/sessions/SessionCreateView.vue') },
  { path: '/sessions/:id/edit', name: 'session-edit', component: () => import('../views/sessions/SessionCreateView.vue'), props: true },
  { path: '/learning-paths', name: 'learning-path-list', component: () => import('../views/learning-paths/LearningPathListView.vue') },
  { path: '/learning-paths/new', name: 'learning-path-create', component: () => import('../views/learning-paths/LearningPathCreateView.vue') },
  { path: '/learning-paths/:id/edit', name: 'learning-path-edit', component: () => import('../views/learning-paths/LearningPathCreateView.vue'), props: true },
  { path: '/administrators', name: 'admin-list', component: () => import('../views/admins/AdminListView.vue') },
  { path: '/activity-log', name: 'activity-log', component: () => import('../views/activity/ActivityLogView.vue') },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

// Avant chaque page : seul un admin connecté peut entrer
router.beforeEach(async (to) => {
  const admin = await loadCurrentAdmin() // un seul appel à /auth/me par chargement
  if (to.name === 'login') {
    return admin ? '/dashboard' : true   // déjà connecté → tableau de bord
  }
  if (to.meta.public) return true
  return admin ? true : '/login'
})

export default router
