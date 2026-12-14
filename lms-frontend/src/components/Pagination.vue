<script setup>
import { ref, computed } from 'vue'

// Barre de pagination sous une liste (utilisée avec v-model:page="currentPage").
// La page découpe elle-même sa liste filtrée ; ce composant affiche seulement la barre.
const props = defineProps({
  page: { type: Number, required: true },      // page courante (à partir de 1)
  pageSize: { type: Number, required: true },  // éléments par page
  total: { type: Number, required: true }      // nombre de lignes de la liste filtrée
})

const emit = defineEmits(['update:page'])

const root = ref(null)

// Nombre de pages (au moins 1)
const pageCount = computed(() => Math.max(1, Math.ceil(props.total / props.pageSize)))

// "Showing 11–20 of 43"
const firstShown = computed(() => (props.page - 1) * props.pageSize + 1)
const lastShown = computed(() => Math.min(props.page * props.pageSize, props.total))

// Numéros affichés : au plus 5 autour de la page courante, + la première et la dernière, "…" entre les deux
const pageItems = computed(() => {
  let start = Math.max(1, props.page - 2)
  const end = Math.min(pageCount.value, start + 4)
  start = Math.max(1, end - 4)

  const items = []
  if (start > 1) items.push(1)
  if (start > 2) items.push('…')
  for (let p = start; p <= end; p++) items.push(p)
  if (end < pageCount.value - 1) items.push('…')
  if (end < pageCount.value) items.push(pageCount.value)
  return items
})

// Change de page, puis remonte en haut : c'est le conteneur de MainLayout qui défile, pas la fenêtre
const goTo = (p) => {
  if (p < 1 || p > pageCount.value || p === props.page) return
  emit('update:page', p)
  root.value?.closest('.overflow-y-auto')?.scrollTo({ top: 0, behavior: 'smooth' })
}
</script>

<template>
  <!-- Pas de barre s'il n'y a qu'une page (ou aucune ligne) -->
  <div v-if="total > pageSize" ref="root" class="flex flex-col sm:flex-row items-center justify-between gap-3 pt-2">
    <p class="text-xs text-ink/50">Showing {{ firstShown }}–{{ lastShown }} of {{ total }}</p>

    <div class="flex items-center gap-1">
      <button
        type="button"
        @click="goTo(page - 1)"
        :disabled="page === 1"
        title="Previous page" aria-label="Previous page"
        class="p-1.5 text-ink/60 hover:text-primary transition-colors cursor-pointer disabled:opacity-30 disabled:cursor-not-allowed"
      >
        <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 19l-7-7 7-7"/></svg>
      </button>

      <template v-for="(item, index) in pageItems" :key="index">
        <span v-if="item === '…'" class="px-2 text-xs text-ink/40">…</span>
        <button
          v-else
          type="button"
          @click="goTo(item)"
          :class="item === page ? 'bg-primary text-white border-primary' : 'bg-white text-ink/70 border-mist hover:bg-cream'"
          class="min-w-[32px] px-2 py-1.5 rounded-lg text-xs font-semibold border transition-colors cursor-pointer"
        >
          {{ item }}
        </button>
      </template>

      <button
        type="button"
        @click="goTo(page + 1)"
        :disabled="page === pageCount"
        title="Next page" aria-label="Next page"
        class="p-1.5 text-ink/60 hover:text-primary transition-colors cursor-pointer disabled:opacity-30 disabled:cursor-not-allowed"
      >
        <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7"/></svg>
      </button>
    </div>
  </div>
</template>
