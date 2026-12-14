/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        ink: '#12304a',
        muted: '#667f92',
        navy: '#102d46',
        teal: '#159b9a',
        aqua: '#e8f7f8',
        canvas: '#f5fbff',
      },
      fontFamily: {
        sans: ['Inter', 'ui-sans-serif', 'system-ui', 'sans-serif'],
      },
      boxShadow: {
        card: '0 12px 40px rgba(20, 67, 94, .08)',
        soft: '0 8px 26px rgba(20, 67, 94, .07)',
      },
    },
  },
  plugins: [],
};
