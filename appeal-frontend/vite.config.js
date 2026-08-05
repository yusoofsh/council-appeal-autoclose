import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Proxy /appeals to the Spring Boot backend so the browser sees a single origin.
// Backend port is 8081 (8080 is often taken); change here if you run it elsewhere.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/appeals': {
        target: 'http://localhost:8081',
        changeOrigin: true,
      },
    },
  },
})
