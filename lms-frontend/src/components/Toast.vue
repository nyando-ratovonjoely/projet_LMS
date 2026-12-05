<script>
import { ref } from 'vue'

// Message de confirmation vert, en haut à droite sous l'en-tête (visible sans remonter la page),
// qui disparaît seul (un seul message à la fois).
// Placé une fois dans MainLayout ; les pages appellent showToast('Training saved.').
// Le message est gardé dans un simple ref (comme l'admin connecté dans authService) :
// il reste visible même si la page change juste après (ex : retour à la liste après un enregistrement).
const message = ref('')
let timer = null

export function showToast(text) {
  message.value = text
  clearTimeout(timer)
  timer = setTimeout(() => { message.value = '' }, 3500)
}

export default {
  setup() {
    return { message }
  }
}
</script>

<template>
  <Transition
    enter-active-class="transition duration-200 ease-out"
    enter-from-class="opacity-0 -translate-y-2"
    leave-active-class="transition duration-200 ease-in"
    leave-to-class="opacity-0 -translate-y-2"
  >
    <div
      v-if="message"
      role="status"
      aria-live="polite"
      class="fixed top-[calc(4.5rem+0.75rem)] right-4 left-4 sm:left-auto z-[60] flex items-center gap-2 bg-primary text-white text-sm font-semibold px-4 py-3 rounded-lg shadow-lg sm:max-w-md"
    >
      <svg class="w-4 h-4 flex-shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M5 13l4 4L19 7"/></svg>
      <span>{{ message }}</span>
    </div>
  </Transition>
</template>
