import { defineStore } from 'pinia'
import { ref } from 'vue'
import { initialFormations } from '../data/formations'

export const useFormationsStore = defineStore('formations', () => {
  const formations = ref(initialFormations.map(f => ({ ...f })))

  const getFormationById = (id) => formations.value.find(f => f.id === Number(id))

  const addFormation = (formationData) => {
    formations.value.unshift({ ...formationData, id: Date.now() })
  }

  const updateFormation = (formationData) => {
    const index = formations.value.findIndex(f => f.id === formationData.id)
    if (index !== -1) {
      formations.value[index] = { ...formations.value[index], ...formationData }
    }
  }

  const publishFormation = (formationId) => {
    const formation = getFormationById(formationId)
    if (formation) formation.status = 'PUBLISHED'
  }

  const duplicateFormation = (formationId) => {
    const formation = getFormationById(formationId)
    if (!formation) return
    formations.value.unshift({
      ...formation,
      id: Date.now(),
      title: `${formation.title} (Copy)`,
      status: 'DRAFT',
      assignedTrainerIds: [],
      sessions: []
    })
  }

  const assignTrainers = ({ formationId, trainerIds }) => {
    const formation = getFormationById(formationId)
    if (formation) formation.assignedTrainerIds = trainerIds
  }

  const addSession = ({ formationId, session }) => {
    const formation = getFormationById(formationId)
    if (formation) {
      if (!formation.sessions) formation.sessions = []
      formation.sessions.push(session)
    }
  }

  const saveQuiz = ({ formationId, quiz }) => {
    const formation = getFormationById(formationId)
    if (formation) formation.quiz = quiz
  }

  return {
    formations,
    getFormationById,
    addFormation,
    updateFormation,
    publishFormation,
    duplicateFormation,
    assignTrainers,
    addSession,
    saveQuiz
  }
})
