/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{vue,js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        navy: '#1D4171',
        cyan: '#00AFD2',
        teal: '#18A999',
        gold: '#D8A84E',
        charcoal: '#263238',
        ice: '#F4F7F9',
      }
    },
  },
  plugins: [],
}