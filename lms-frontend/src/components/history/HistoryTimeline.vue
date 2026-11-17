<script setup>
import { ref, computed, onMounted } from 'vue'
import { getErrorMessage } from '../../services/api'
import { getTimeline } from '../../services/historyService'

// Historique simple : une ligne par action (formations, sessions, learning paths)
const props = defineProps({
  entity: { type: String, required: true },               // ex : 'TRAINING'
  entityId: { type: [String, Number], required: true },   // ex : 5
  labels: { type: Object, default: () => ({}) },          // noms lisibles des champs
  statusOnly: { type: Boolean, default: false }           // seulement les changements de statut (entreprises, formateurs)
})

const entries = ref([])
const loading = ref(true)
const errorMessage = ref('')

// Au montage : on charge la chronologie (le composant est recréé à chaque ouverture)
onMounted(async () => {
  try {
    entries.value = await getTimeline(props.entity, props.entityId)
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
})

// Lignes affichées : toutes, ou seulement les changements de statut (ceux qui ont un ancien statut)
const visibleEntries = computed(() =>
  props.statusOnly ? entries.value.filter(e => e.fromStatus) : entries.value
)

// Champs techniques calculés : jamais affichés ("Structure" suffit)
const hiddenFields = ['moduleCount', 'lessonCount']

// Libellé d'un champ ; sinon "maxParticipants" → "Max participants"
const fieldLabel = (field) => {
  if (props.labels[field]) return props.labels[field]
  const words = field.replace(/([A-Z])/g, ' $1').toLowerCase()
  return words.charAt(0).toUpperCase() + words.slice(1)
}

// Détail d'une ligne : champs modifiés, ou "Ancien → Nouveau" (+ motif)
const detail = (entry) => {
  if (entry.changedFields.length > 0) {
    return entry.changedFields.filter(f => !hiddenFields.includes(f)).map(fieldLabel).join(', ')
  }
  if (entry.fromStatus) {
    const text = `${entry.fromStatus} → ${entry.toStatus}`
    return entry.reason ? `${text} · Reason: ${entry.reason}` : text
  }
  return ''
}

// Date et heure, dans le fuseau horaire de l'utilisateur
const formatDate = (date) => new Date(date).toLocaleString()

// Couleur du badge selon l'action
const badgeClass = (action) => {
  if (action === 'Archived' || action === 'Cancelled' || action === 'Deactivated') return 'bg-coral/10 text-coral'
  if (action === 'Back to draft' || action === 'Started' || action === 'Replanned') return 'bg-gold/15 text-gold-dark'
  if (action === 'Completed') return 'bg-ink/10 text-ink/60'
  if (action === 'Updated') return 'bg-primary-dark/10 text-primary-dark'
  return 'bg-primary/10 text-primary'   // Created, Published, Republished
}
</script>

<template>
  <div class="bg-white p-6 sm:p-8 rounded-xl border border-mist shadow-xs space-y-4">
    <h2 class="text-[11px] font-bold text-primary-dark uppercase tracking-wider">
      {{ statusOnly ? 'Status changes' : 'History' }}
    </h2>

    <p v-if="loading" class="text-xs text-ink/40">Loading...</p>
    <p v-else-if="errorMessage" class="text-xs text-coral">{{ errorMessage }}</p>
    <p v-else-if="visibleEntries.length === 0" class="text-xs text-ink/40">
      {{ statusOnly ? 'No status change yet.' : 'No history yet.' }}
    </p>

    <div v-else class="divide-y divide-mist">
      <div v-for="(entry, index) in visibleEntries" :key="index" class="py-2 flex flex-wrap items-center gap-x-4 gap-y-1 text-xs">
        <span class="text-ink/60 whitespace-nowrap w-36">{{ formatDate(entry.date) }}</span>
        <span class="text-ink/60 w-40 truncate" :title="entry.adminName">{{ entry.adminName }}</span>
        <span class="px-2 py-0.5 rounded-md font-semibold" :class="badgeClass(entry.action)">{{ entry.action }}</span>
        <!-- Statuts seuls : l'action suffit ("Deactivated" dit déjà Active → Inactive) -->
        <span v-if="!statusOnly" class="text-ink flex-1 min-w-0">{{ detail(entry) }}</span>
      </div>
    </div>
  </div>
</template>
