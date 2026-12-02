import api from './api'

// Une fonction = une adresse de l'API Quiz (le quiz est rattaché à une formation)

// Le quiz d'une formation (ou NOT_GENERATED avec le nombre de questions et la durée prévus)
export async function getQuiz(trainingId) {
  const response = await api.get(`/trainings/${trainingId}/quiz`)
  return response.data
}

// Générer le quiz avec l'IA (une seule fois) ; numberOfQuestions facultatif (sans valeur : le nombre calculé)
export async function generateQuiz(trainingId, numberOfQuestions = null) {
  await api.post(`/trainings/${trainingId}/quiz/generate`, { numberOfQuestions })
}

// Créer le quiz à la main, sans l'IA (questions vides, une seule fois) ; numberOfQuestions facultatif
export async function createManualQuiz(trainingId, numberOfQuestions = null) {
  await api.post(`/trainings/${trainingId}/quiz/manual`, { numberOfQuestions })
}

// Importer un quiz existant depuis un fichier Excel (.xlsx, format du modèle), une seule fois
export async function importQuiz(trainingId, file) {
  const formData = new FormData()
  formData.append('file', file)
  await api.post(`/trainings/${trainingId}/quiz/import`, formData)
}

// Télécharger le modèle Excel vide (6 colonnes + une ligne d'exemple)
export async function downloadQuizTemplate() {
  const response = await api.get('/quiz/import-template', { responseType: 'blob' })
  const url = URL.createObjectURL(response.data)
  const link = document.createElement('a')
  link.href = url
  link.download = 'quiz-import-template.xlsx'
  link.click()
  URL.revokeObjectURL(url)
}

// Enregistrer les corrections de l'admin
export async function updateQuiz(trainingId, data) {
  await api.put(`/trainings/${trainingId}/quiz`, data)
}

// Valider le quiz (définitif)
export async function validateQuiz(trainingId) {
  await api.patch(`/trainings/${trainingId}/quiz/validate`)
}