import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useLearningPathsStore = defineStore('learningPaths', () => {
  const learningPaths = ref([])

  const createLearningPath = (pathData) => {
    learningPaths.value.unshift(pathData)
  }

  const deleteLearningPath = (pathId) => {
    learningPaths.value = learningPaths.value.filter(p => p.id !== pathId)
  }

  return { learningPaths, createLearningPath, deleteLearningPath }
})
