import api from './api'

// Import des PDF : tout ce qui concerne les fichiers est dans ce service

// Envoie un PDF au module d'import ; renvoie { fileUrl, name, fileExtension, size }
export async function uploadPdf(file) {
  const formData = new FormData()
  formData.append('file', file)
  const response = await api.post('/files', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
  return response.data
}

// Adresse complète pour ouvrir un PDF, ex : "/files/3f2a....pdf" → "http://localhost:8080/api/files/3f2a....pdf"
export function fileLink(fileUrl) {
  return `${import.meta.env.VITE_API_URL}${fileUrl}`
}