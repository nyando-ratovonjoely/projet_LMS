import api from './api'

// Une fonction = une adresse de l'API des administrateurs

// Tous les admins, avec leur statut actuel
export async function getAdmins() {
  const response = await api.get('/admins')
  return response.data
}

// Ajouter un admin à partir de son email (le prénom et le nom sont déduits par le backend)
export async function createAdmin(email) {
  const response = await api.post('/admins', { email })
  return response.data
}

export async function deactivateAdmin(id) {
  await api.patch(`/admins/${id}/deactivate`)
}

export async function activateAdmin(id) {
  await api.patch(`/admins/${id}/activate`)
}
