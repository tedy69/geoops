import { fileURLToPath } from 'node:url';
import { defineConfig } from 'vite';

export default defineConfig({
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
  build: { target: 'safari16' },
});
