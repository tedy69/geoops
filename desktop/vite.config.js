import { fileURLToPath } from 'node:url';
import tailwindcss from '@tailwindcss/vite';
import { defineConfig } from 'vite';

export default defineConfig({
  plugins: [tailwindcss()],
  clearScreen: false,
  esbuild: { jsx: 'automatic' },
  server: {
    host: '127.0.0.1',
    port: 1420,
    strictPort: true,
    fs: {
      allow: [fileURLToPath(new URL('./', import.meta.url)), fileURLToPath(new URL('../shared/', import.meta.url))],
    },
  },
  build: {
    target: 'safari16',
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.includes('/node_modules/echarts/') || id.includes('/node_modules/zrender/')) return 'charts';
        },
      },
    },
  },
});
