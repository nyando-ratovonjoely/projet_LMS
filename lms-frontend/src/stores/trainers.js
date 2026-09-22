import { defineStore } from 'pinia'
import { ref } from 'vue'
import { initialTrainers } from '../data/trainers'

export const useTrainersStore = defineStore('trainers', () => {
  const trainers = ref(initialTrainers.map(t => ({ ...t })))

  const addTrainer = (trainer) => {
    trainers.value.unshift(trainer)
  }

  const updateTrainer = (updatedTrainer) => {
    const index = trainers.value.findIndex(t => t.id === updatedTrainer.id)
    if (index !== -1) {
      trainers.value[index] = { ...trainers.value[index], ...updatedTrainer }
    }
  }

  const toggleTrainerStatus = (trainerId) => {
    const trainer = trainers.value.find(t => t.id === trainerId)
    if (trainer) trainer.isActive = !trainer.isActive
  }

  return { trainers, addTrainer, updateTrainer, toggleTrainerStatus }
})
