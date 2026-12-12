import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5190,
    proxy: {
      '/api': 'http://localhost:8095',
      '/actuator': 'http://localhost:8095',
      '/swagger-ui': 'http://localhost:8095',
      '/v3': 'http://localhost:8095',
    },
  },
})
