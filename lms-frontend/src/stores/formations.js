import { defineStore } from 'pinia'
import { ref } from 'vue'
import { initialFormations } from '../data/formations'

export const useFormationsStore = defineStore('formations', () => {
  const formations = ref(initialFormations.map(f => ({ ...f })))

  const getFormationById = (id) => formations.value.find(f => f.id === Number(id))

  const saveQuiz = ({ formationId, quiz }) => {
    const formation = getFormationById(formationId)
    if (formation) formation.quiz = quiz
  }

  return {
    formations,
    getFormationById,
    saveQuiz
  }
})
