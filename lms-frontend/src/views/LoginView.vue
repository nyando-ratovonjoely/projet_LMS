<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { loginUrl, demoLoginEnabled, demoLoginUrl } from '../services/authService'
import salesforceLogo from '../assets/Salesforce Logo.jpg'   // logo officiel (fichier non modifié)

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
    <div class="w-full max-w-sm bg-white p-8 rounded-lg border border-mist shadow-xs space-y-6 text-center">
      <!-- Logo et nom de l'application -->
      <div class="flex flex-col items-center gap-3">
        <div class="w-12 h-12 rounded-lg bg-gold flex items-center justify-center font-bold text-ink text-xl shadow-xs">
          S
        </div>
        <div>
          <h1 class="font-bold text-xl text-primary-dark tracking-wide">Spoon LMS</h1>
          <p class="text-xs text-gold-dark font-semibold">Back-office</p>
        </div>
      </div>

      <p class="text-sm text-ink/60">Administration back-office. Sign in with your Spoon Consulting Salesforce account.</p>

      <p v-if="errorMessage" class="text-xs text-coral bg-coral/10 rounded-lg px-3 py-2">{{ errorMessage }}</p>

      <!-- Mode offline (soutenance) : connexion de démonstration, formulaire envoyé en pleine page au backend -->
      <form v-if="demoLoginEnabled" method="post" :action="demoLoginUrl()">
        <button
          type="submit"
          class="w-full h-11 inline-flex items-center justify-center px-4 rounded-md bg-white border border-gray-300 hover:bg-gray-50 text-gray-700 text-sm font-medium transition-colors cursor-pointer"
        >
          Sign in (demo)
        </button>
      </form>

      <!-- Navigation pleine page vers le backend (pas d'appel axios) -->
      <a
        v-else
        :href="loginUrl()"
        class="w-full h-11 overflow-hidden inline-flex items-center justify-center gap-3 px-4 rounded-md bg-white border border-gray-300 hover:bg-gray-50 text-gray-700 text-sm font-medium transition-colors cursor-pointer"
      >
        <!-- Logo officiel, tel quel : image agrandie (grandes marges blanches), le bouton cache ce qui dépasse -->
        <img :src="salesforceLogo" alt="Salesforce" class="h-16 w-auto -my-3 -mx-7 mix-blend-multiply" />
        Sign in with Salesforce
      </a>
    </div>
  </div>
</template>
