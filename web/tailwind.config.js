/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        display: ['"Space Grotesk"', 'system-ui', 'sans-serif'],
        sans: ['"Plus Jakarta Sans"', 'system-ui', 'sans-serif'],
      },
      colors: {
        obsidian: '#06080F',
        midnight: '#0C101B',
        glass: '#151A2A',
        pearl: '#F5F7FD',
        slateMuted: '#A2ABC4',
      },
    },
  },
  plugins: [],
};
