<script setup>
import { ref, onMounted } from 'vue'
import { getErrorMessage } from '../../services/api'
import { getHistory } from '../../services/historyService'

// Paramètres reçus de la page qui utilise le composant
const props = defineProps({
  entity: { type: String, required: true },               // ex : 'COMPANY'
  entityId: { type: [String, Number], required: true },   // ex : 3
  labels: { type: Object, default: () => ({}) },          // noms lisibles des champs
  formatValue: { type: Function, default: null }          // mise en forme d'une valeur (optionnel)
})

const rows = ref([])          // lignes d'historique (une par champ modifié)
const loading = ref(true)
const errorMessage = ref('')

// Au chargement : on récupère l'historique depuis l'API
onMounted(async () => {
  try {
    rows.value = await getHistory(props.entity, props.entityId)
  } catch (error) {
    errorMessage.value = getErrorMessage(error)
  } finally {
    loading.value = false
  }
})

// Nom lisible d'un champ (ou le nom technique si pas de libellé)
const fieldLabel = (field) => props.labels[field] || field

// Valeur affichée ("—" si vide)
const displayValue = (field, value) => {
  if (value === null || value === undefined || value === '') return '—'
  return props.formatValue ? props.formatValue(field, value) : value
}

// Date lisible, dans le fuseau horaire de l'utilisateur
const formatDate = (date) => new Date(date).toLocaleString()

// On affiche la date, l'action et l'auteur une seule fois par action
const isFirstRowOfAction = (index) =>
  index === 0 || rows.value[index - 1].actionId !== rows.value[index].actionId

// Couleur du badge selon le type d'action
const badgeClass = (code) => {
  if (code === 'CREATE') return 'bg-primary/10 text-primary'
  if (code === 'DELETE') return 'bg-coral/10 text-coral'
  return 'bg-primary-dark/10 text-primary-dark'
}
</script>

<template>
  <div class="bg-white p-6 sm:p-8 rounded-xl border border-mist shadow-xs space-y-4">
    <h2 class="text-[11px] font-bold text-primary-dark uppercase tracking-wider">Change History</h2>

    <p v-if="loading" class="text-xs text-ink/40">Loading...</p>
    <p v-else-if="errorMessage" class="text-xs text-coral">{{ errorMessage }}</p>
    <p v-else-if="rows.length === 0" class="text-xs text-ink/40">No change recorded yet.</p>

    <div v-else class="overflow-x-auto">
      <table class="w-full text-left text-xs min-w-[600px]">
        <thead class="text-[10px] font-bold text-ink/50 uppercase border-b border-mist">
          <tr>
            <th class="py-2 pr-3">Date</th>
            <th class="py-2 pr-3">Action</th>
            <th class="py-2 pr-3">By</th>
            <th class="py-2 pr-3">Field</th>
            <th class="py-2 pr-3">Old value</th>
            <th class="py-2">New value</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(row, index) in rows" :key="index"
              :class="isFirstRowOfAction(index) ? 'border-t border-mist' : ''">
            <td class="py-2 pr-3 text-ink/60 whitespace-nowrap">
              <span v-if="isFirstRowOfAction(index)">{{ formatDate(row.actionDate) }}</span>
            </td>
            <td class="py-2 pr-3">
              <span v-if="isFirstRowOfAction(index)"
                    class="px-2 py-0.5 rounded-md font-semibold" :class="badgeClass(row.actionCode)">
                {{ row.actionLabel }}
              </span>
            </td>
            <td class="py-2 pr-3 text-ink/60">
              <span v-if="isFirstRowOfAction(index)">{{ row.adminName || '—' }}</span>
            </td>
            <td class="py-2 pr-3 font-semibold text-primary-dark">{{ fieldLabel(row.fieldName) }}</td>
            <td class="py-2 pr-3 text-ink/50 line-through">{{ displayValue(row.fieldName, row.oldValue) }}</td>
            <td class="py-2 text-ink">{{ displayValue(row.fieldName, row.newValue) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>