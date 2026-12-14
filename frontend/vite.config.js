import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig(({ mode }) => ({
  plugins: [react()],
  base: mode === 'pages' ? '/event-booking-platform/' : '/',
  server: {
    proxy: { '/api': 'http://localhost:8080' },
  },
}))
