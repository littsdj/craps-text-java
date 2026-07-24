import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Proxy API calls to the Spring Boot backend during `npm run dev`, so the frontend can
    // use same-origin relative URLs (/api/...) exactly like it does in production. No CORS.
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
