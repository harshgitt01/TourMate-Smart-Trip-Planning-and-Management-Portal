import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  // Shares the .env in the repository root. Only VITE_ variables reach the browser.
  envDir: '..',
  server: {
    proxy: { '/api': 'http://localhost:8090' },
  },
})
