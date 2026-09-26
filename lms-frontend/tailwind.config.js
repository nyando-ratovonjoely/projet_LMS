/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{vue,js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        // Couleur principale (boutons, liens, états actifs)
        primary: '#16756F',
        'primary-dark': '#073F3B',
        'primary-darker': '#071F20',
        // Texte et fonds sombres (sidebar)
        ink: '#252A29',
        'ink-dark': '#1C201F',
        // Bordures et fonds clairs
        mist: '#E7ECE8',
        cream: '#F8F6F0',
        // Accent doré (statuts "brouillon", badges, mise en avant)
        gold: '#D6A33A',
        'gold-dark': '#9E731C',
        // Accent corail (erreurs, suppression, statut "archivé")
        coral: '#D9684A',
      }
    },
  },
  plugins: [],
}