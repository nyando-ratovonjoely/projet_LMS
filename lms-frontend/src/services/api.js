import axios from 'axios'

// Client HTTP unique pour appeler le backend Spring Boot
const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL,
  headers: { 'Content-Type': 'application/json' },
  // Envoie le cookie de session (JSESSIONID) à chaque appel : l'admin reste connecté
  withCredentials: true
})

// Réponse 401 = pas (ou plus) connecté : retour à la page de connexion
// (sauf pour /auth/me : c'est le routeur qui gère ce cas)
api.interceptors.response.use(
  (response) => response,
  (error) => {
    const isAuthCheck = error.config?.url === '/auth/me'
    if (error.response?.status === 401 && !isAuthCheck && window.location.pathname !== '/login') {
      window.location.assign('/login')
    }
    return Promise.reject(error)
  }
)

// Transforme une erreur du backend en message lisible
// (le backend renvoie toujours le format ErrorResponse)
export function getErrorMessage(error) {
  return error.response?.data?.message || 'Unable to reach the server'
}

// Renvoie les erreurs par champ (validation), ex : { name: "Name is required" }
export function getFieldErrors(error) {
  return error.response?.data?.fieldErrors || {}
}

export default api
