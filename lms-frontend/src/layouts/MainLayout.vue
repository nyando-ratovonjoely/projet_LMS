<template>
  <div class="flex h-screen bg-[#F8F6F0] font-sans text-[#252A29] antialiased overflow-hidden">
    <Sidebar
      :is-collapsed="isCollapsed"
      :is-mobile-menu-open="isMobileMenuOpen"
      @toggle-collapse="isCollapsed = !isCollapsed"
      @close-mobile-menu="isMobileMenuOpen = false"
    />

    <div class="flex-1 flex flex-col min-w-0 overflow-y-auto">
      <slot :open-mobile-menu="openMobileMenu" />
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import Sidebar from '../components/layout/Sidebar.vue'

const isCollapsed = ref(false)
const isMobileMenuOpen = ref(false)

const openMobileMenu = () => {
  isMobileMenuOpen.value = true
}
</script>
