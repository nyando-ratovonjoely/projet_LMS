<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import MainLayout from '../../layouts/MainLayout.vue'
import { useCompaniesStore } from '../../stores/companies'
import {
  countrySuggestions,
  phoneCodeForCountry,
  isMadagascar as checkIsMadagascar,
  isMauritius as checkIsMauritius
} from '../../data/countries'

const route = useRoute()
const router = useRouter()
const companiesStore = useCompaniesStore()

const isEditMode = computed(() => !!route.params.id)
const editingCompany = isEditMode.value ? companiesStore.getCompanyById(route.params.id) : null

const emptyForm = () => ({
  id: null,
  name: '',
  email: '',
  phoneNumber: '',
  country: 'Mauritius',
  address: '',
  brief: '',
  nif: '',
  stat: '',
  brn: '',
  tan: '',
  taxId: '',
  isActive: true
})

const buildFormFromCompany = (company) => {
  const code = phoneCodeForCountry(company.country)
  const phoneNumber = code && company.phone && company.phone.startsWith(code)
    ? company.phone.slice(code.length).trim()
    : (company.phone || '')

  return { ...emptyForm(), ...company, phoneNumber }
}

const form = ref(editingCompany ? buildFormFromCompany(editingCompany) : emptyForm())

const isMadagascar = computed(() => checkIsMadagascar(form.value.country))
const isMauritius = computed(() => checkIsMauritius(form.value.country))
const currentPhoneCode = computed(() => phoneCodeForCountry(form.value.country))

const handleSubmit = () => {
  const { phoneNumber, ...rest } = form.value
  const phone = [currentPhoneCode.value, phoneNumber].filter(Boolean).join(' ')

  if (isEditMode.value) {
    companiesStore.saveCompany({ ...rest, phone })
  } else {
    companiesStore.saveCompany({ ...rest, phone, id: Date.now(), isActive: true })
  }
  router.push('/companies')
}
</script>

<template>
  <MainLayout v-slot="{ openMobileMenu }">
    <!-- Top Bar -->
    <header class="h-28 bg-white border-b border-mist px-6 sm:px-12 flex items-center justify-between sticky top-0 z-10 shadow-xs">
      <div class="flex items-center gap-4">
        <button @click="openMobileMenu" class="lg:hidden p-2 rounded-lg text-ink hover:bg-cream">
          <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>

        <div class="space-y-0.5">
          <h1 class="text-base sm:text-lg font-bold text-primary-dark uppercase tracking-wider leading-tight">
            {{ isEditMode ? 'Edit Company' : 'Register New Company' }}
          </h1>
          <p class="hidden sm:block text-xs font-normal text-ink/60">
            {{ isEditMode ? 'Update this partner company\'s details' : 'Add a new partner company affiliated with your training providers' }}
          </p>
        </div>
      </div>

      <RouterLink
        to="/companies"
        class="text-ink/70 hover:text-primary-dark px-4 py-2.5 rounded-lg text-xs font-semibold flex items-center gap-2 border border-mist hover:bg-cream transition-all cursor-pointer"
      >
        <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18"/></svg>
        Back to Companies
      </RouterLink>
    </header>

    <!-- Form Content -->
    <main class="p-6 sm:p-10 max-w-3xl w-full mx-auto space-y-6">
      <form @submit.prevent="handleSubmit" class="space-y-6">
        <div class="bg-white p-6 sm:p-8 rounded-xl border border-mist shadow-xs space-y-4">
          <div>
            <label class="block text-[11px] font-bold text-primary-dark uppercase mb-1">Company Name *</label>
            <input v-model="form.name" required type="text" class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-primary-dark uppercase mb-1">Contact Email *</label>
            <input v-model="form.email" required type="email" class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-primary-dark uppercase mb-1">Country *</label>
            <select v-model="form.country" required class="w-full border border-mist rounded-lg p-2.5 text-xs bg-white focus:ring-2 focus:ring-primary focus:outline-none">
              <option v-for="country in countrySuggestions" :key="country" :value="country">{{ country }}</option>
            </select>
          </div>

          <!-- Dynamic tax fields, right below Country -->
          <div>
            <div v-if="isMadagascar" class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-[10px] font-bold text-ink/60 uppercase mb-1">NIF</label>
                <input v-model="form.nif" type="text" placeholder="Tax Identification Number" class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
              </div>
              <div>
                <label class="block text-[10px] font-bold text-ink/60 uppercase mb-1">STAT</label>
                <input v-model="form.stat" type="text" placeholder="Statistical number" class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
              </div>
            </div>

            <div v-else-if="isMauritius" class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-[10px] font-bold text-ink/60 uppercase mb-1">BRN</label>
                <input v-model="form.brn" type="text" placeholder="Business Registration Number" class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
              </div>
              <div>
                <label class="block text-[10px] font-bold text-ink/60 uppercase mb-1">TAN</label>
                <input v-model="form.tan" type="text" placeholder="Tax Account Number" class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
              </div>
            </div>

            <div v-else>
              <label class="block text-[10px] font-bold text-ink/60 uppercase mb-1">Registration / Tax ID</label>
              <input v-model="form.taxId" type="text" placeholder="Local registration or tax number (optional)" class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
            </div>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-primary-dark uppercase mb-1">Phone</label>
            <div class="flex gap-1.5">
              <span class="inline-flex items-center px-2 rounded-lg border border-mist bg-cream text-xs font-bold text-ink">
                {{ currentPhoneCode }}
              </span>
              <input v-model="form.phoneNumber" type="tel" placeholder="e.g. 5712 3456" class="flex-1 border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
            </div>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-primary-dark uppercase mb-1">Address</label>
            <input v-model="form.address" type="text" class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none"/>
          </div>

          <div>
            <label class="block text-[11px] font-bold text-primary-dark uppercase mb-1">Company Brief</label>
            <textarea v-model="form.brief" rows="3" placeholder="Short free-text description of the company's activity..."
              class="w-full border border-mist rounded-lg p-2.5 text-xs focus:ring-2 focus:ring-primary focus:outline-none resize-none"/>
          </div>
        </div>

        <!-- Actions -->
        <div class="flex items-center justify-end gap-3 pt-2">
          <RouterLink
            to="/companies"
            class="px-6 py-3 text-xs font-semibold text-ink/60 hover:bg-cream rounded-lg transition-colors cursor-pointer"
          >
            Cancel
          </RouterLink>
          <button
            type="submit"
            class="bg-primary hover:bg-primary-dark text-white px-8 py-3 rounded-lg text-xs font-bold shadow-sm transition-all cursor-pointer"
          >
            {{ isEditMode ? 'Update Company' : 'Create Company' }}
          </button>
        </div>
      </form>
    </main>
  </MainLayout>
</template>
