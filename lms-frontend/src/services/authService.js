import { ref } from 'vue'
import api from './api'

// Connexion de l'admin avec Salesforce

// Admin connecté, gardé en mémoire (null = personne). Pas de Pinia : un simple ref.
export const currentAdmin = ref(null)
let alreadyChecked = false

// Demande au backend qui est connecté ; renvoie { id, firstName, lastName, email }
export async function getCurrentAdmin() {
  const response = await api.get('/auth/me')
  return response.data
}

// Vérifie une seule fois par chargement de l'application si l'admin est connecté
export async function loadCurrentAdmin() {
  if (!alreadyChecked) {
    try {
      currentAdmin.value = await getCurrentAdmin()
    } catch {
      currentAdmin.value = null // 401 (pas connecté) ou backend injoignable
    }
    alreadyChecked = true
  }
  return currentAdmin.value
}

// Déconnexion : le backend supprime la session, on oublie l'admin
export async function logout() {
  try {
    await api.post('/auth/logout')
  } finally {
    currentAdmin.value = null
    alreadyChecked = true
  }
}

// Adresse du backend qui lance la connexion Salesforce
// ex : "http://localhost:8080/api" → "http://localhost:8080/oauth2/authorization/salesforce"
export function loginUrl() {
  const backendUrl = import.meta.env.VITE_API_URL.replace(/\/api\/?$/, '')
  return `${backendUrl}/oauth2/authorization/salesforce`
}

// Mode offline (soutenance) : connexion de démonstration à la place de Salesforce
export const demoLoginEnabled = import.meta.env.VITE_DEMO_LOGIN === 'true'

// Adresse du backend pour la connexion de démonstration, ex : "http://localhost:8080/api/auth/demo-login"
export function demoLoginUrl() {
  return `${import.meta.env.VITE_API_URL}/auth/demo-login`
}
