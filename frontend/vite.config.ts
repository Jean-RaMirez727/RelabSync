import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// El proxy hace que navegador, frontend y backend compartan origen (localhost:5173):
// la cookie de sesión JSESSIONID viaja sola y no hace falta configurar CORS.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: { '/api': 'http://localhost:8080' },
  },
});
