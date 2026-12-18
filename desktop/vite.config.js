import { fileURLToPath, URL } from 'node:url';
import tailwindcss from '@tailwindcss/vite';
import { defineConfig } from 'vite';

export default defineConfig({
  plugins: [tailwindcss()],
  resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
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
          if (id.includes('/node_modules/maplibre-gl/') || id.includes('/node_modules/.pnpm/@maplibre+')) return 'map';
          if (
            id.includes('/node_modules/sigma/') || id.includes('/node_modules/.pnpm/sigma@')
            || id.includes('/node_modules/graphology') || id.includes('/node_modules/.pnpm/graphology')
            || id.includes('/node_modules/.pnpm/@sigma+')
          ) return 'network';
        },
      },
    },
  },
});
