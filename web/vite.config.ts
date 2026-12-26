import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  // Relative base ensures GitHub Pages subpath & local preview work cleanly
  base: './',
  server: {
    port: 5173,
    open: true,
  },
});
