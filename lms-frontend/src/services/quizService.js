import api from './api'

// Une fonction = une adresse de l'API Quiz (le quiz est rattaché à une formation)

// Le quiz d'une formation (ou NOT_GENERATED avec le nombre de questions et la durée prévus)
export async function getQuiz(trainingId) {
  const response = await api.get(`/trainings/${trainingId}/quiz`)
  return response.data
}

// Générer le quiz avec l'IA (une seule fois)
export async function generateQuiz(trainingId) {
  await api.post(`/trainings/${trainingId}/quiz/generate`)
}

// Créer le quiz à la main, sans l'IA (questions vides, une seule fois)
export async function createManualQuiz(trainingId) {
  await api.post(`/trainings/${trainingId}/quiz/manual`)
}

// Enregistrer les corrections de l'admin
export async function updateQuiz(trainingId, data) {
  await api.put(`/trainings/${trainingId}/quiz`, data)
}

// Valider le quiz (définitif)
export async function validateQuiz(trainingId) {
  await api.patch(`/trainings/${trainingId}/quiz/validate`)
}