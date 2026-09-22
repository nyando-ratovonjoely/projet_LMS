// Référentiel pays partagé (entreprises, formateurs externes, sessions)
export const countrySuggestions = [
  'Mauritius', 'Madagascar', 'France', 'Kenya', 'South Africa', 'Réunion', 'India', 'United Arab Emirates'
]

export const countryFlagMap = {
  mauritius: '🇲🇺',
  madagascar: '🇲🇬',
  france: '🇫🇷',
  kenya: '🇰🇪',
  'south africa': '🇿🇦',
  réunion: '🇷🇪',
  reunion: '🇷🇪',
  india: '🇮🇳',
  'united arab emirates': '🇦🇪'
}

export const countryPhoneCodeMap = {
  mauritius: '+230',
  madagascar: '+261',
  france: '+33',
  kenya: '+254',
  'south africa': '+27',
  réunion: '+262',
  reunion: '+262',
  india: '+91',
  'united arab emirates': '+971'
}

export const normalizeCountry = (str) =>
  (str || '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().trim()

export const countryFlagFor = (country) => countryFlagMap[normalizeCountry(country)] || '🌍'
export const phoneCodeForCountry = (country) => countryPhoneCodeMap[normalizeCountry(country)] || ''

export const isMadagascar = (country) => normalizeCountry(country).includes('madagascar')
export const isMauritius = (country) => ['mauritius', 'maurice'].some(k => normalizeCountry(country).includes(k))

// Sous-ensemble utilisé pour le pays d'un formateur (droit d'exercice MU/MG uniquement)
export const trainerCountryOptions = [
  { code: 'MU', name: 'Mauritius', phoneCode: '+230' },
  { code: 'MG', name: 'Madagascar', phoneCode: '+261' }
]
