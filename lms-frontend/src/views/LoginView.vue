<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { loginUrl } from '../services/authService'

const route = useRoute()

// Message d'erreur selon le paramètre d'URL renvoyé par le backend
const errorMessage = computed(() => {
  if (route.query.error === 'not_admin') return 'Your Salesforce account is not an administrator of this LMS.'
  if (route.query.error !== undefined) return 'Sign-in with Salesforce failed. Please try again.'
  return ''
})
</script>

<template>
  <div class="min-h-screen flex items-center justify-center bg-cream font-sans text-ink antialiased px-4">
    <div class="w-full max-w-sm bg-white p-8 rounded-xl border border-mist shadow-xs space-y-6 text-center">
      <!-- Logo et nom de l'application -->
      <div class="flex flex-col items-center gap-3">
        <div class="w-12 h-12 rounded-lg bg-gold flex items-center justify-center font-bold text-ink text-xl shadow-xs">
          S
        </div>
        <div>
          <h1 class="font-bold text-xl text-primary-dark tracking-wide">Spoon LMS</h1>
          <p class="text-[10px] text-gold-dark font-semibold uppercase tracking-widest">Enterprise LMS</p>
        </div>
      </div>

      <p class="text-sm text-ink/60">Administration back-office. Sign in with your Spoon Consulting Salesforce account.</p>

      <p v-if="errorMessage" class="text-xs text-coral bg-coral/10 rounded-lg px-3 py-2">{{ errorMessage }}</p>

      <!-- Navigation pleine page vers le backend (pas d'appel axios) -->
      <a
        :href="loginUrl()"
        class="w-full inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-lg bg-primary hover:bg-primary-dark text-white text-sm font-semibold transition-colors cursor-pointer"
      >
        Sign in with Salesforce
      </a>
    </div>
  </div>
</template>
