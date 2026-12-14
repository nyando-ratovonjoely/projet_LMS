import axios from 'axios'

// Client HTTP unique pour appeler le backend Spring Boot
const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL,
  headers: { 'Content-Type': 'application/json' }
})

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
