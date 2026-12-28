import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  server: {
    // Same origin for the browser, so the session cookie works without CORS
    proxy: { '/api': process.env.API_URL ?? 'http://localhost:8080' },
  },
})
