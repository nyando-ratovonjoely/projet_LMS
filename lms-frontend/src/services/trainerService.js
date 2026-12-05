import api from './api'

// Une fonction = une adresse de l'API Formateurs

export async function getTrainers() {
  const response = await api.get('/trainers')
  return response.data
}

export async function getTrainer(id) {
  const response = await api.get(`/trainers/${id}`)
  return response.data
}

// Fiche du formateur : { trainer, trainings, sessions }
export async function getTrainerProfile(id) {
  const response = await api.get(`/trainers/${id}/profile`)
  return response.data
}

export async function createExternalTrainer(data) {
  const response = await api.post('/trainers/external', data)
  return response.data
}

export async function updateExternalTrainer(id, data) {
  const response = await api.put(`/trainers/external/${id}`, data)
  return response.data
}

// Formateurs internes : employés lus dans Salesforce

// Employés actifs de Salesforce pas encore formateurs
export async function getInternalCandidates() {
  const response = await api.get('/trainers/internal/candidates')
  return response.data
}

// data = { salesforceEmployeeId, specialty }
export async function createInternalTrainer(data) {
  const response = await api.post('/trainers/internal', data)
  return response.data
}

// data = { specialty } (le reste appartient à Salesforce)
export async function updateInternalTrainer(id, data) {
  const response = await api.put(`/trainers/${id}/internal`, data)
  return response.data
}

// Synchroniser les formateurs internes avec Salesforce : renvoie le résumé
// { checked, updated, deactivated, unchanged, skippedInactive, toHandle: [{ trainerId, name, reason }] }
export async function syncTrainersWithSalesforce() {
  const response = await api.post('/trainers/sync-salesforce')
  return response.data
}

// Fichier Excel des formateurs affichés : on envoie leurs ids, dans l'ordre de l'écran ;
// le fichier est reçu comme un fichier binaire (Blob)
export async function exportTrainers(ids) {
  const response = await api.post('/trainers/export', ids, { responseType: 'blob' })
  return response.data
}

export async function activateTrainer(id) {
  await api.patch(`/trainers/${id}/activate`)
}

export async function deactivateTrainer(id) {
  await api.patch(`/trainers/${id}/deactivate`)
}