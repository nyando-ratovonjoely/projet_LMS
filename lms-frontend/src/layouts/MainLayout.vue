<script setup>
import { ref } from 'vue'
import Sidebar from '../components/layout/Sidebar.vue'
import Toast from '../components/Toast.vue'

const isCollapsed = ref(false)
const isMobileMenuOpen = ref(false)

const openMobileMenu = () => {
  isMobileMenuOpen.value = true
}
</script>

<template>
  <div class="flex h-screen bg-cream font-sans text-ink antialiased overflow-hidden">
    <Sidebar
      :is-collapsed="isCollapsed"
      :is-mobile-menu-open="isMobileMenuOpen"
      @toggle-collapse="isCollapsed = !isCollapsed"
      @close-mobile-menu="isMobileMenuOpen = false"
    />

    <div class="flex-1 flex flex-col min-w-0 overflow-y-auto">
      <slot :open-mobile-menu="openMobileMenu" />
    </div>

    <!-- Message de confirmation (vert), commun à toutes les pages -->
    <Toast />
  </div>
</template>
