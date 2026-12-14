/// <reference types="vitest/config" />
import path from 'node:path'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: {
      // "@/components/ui/button" instead of "../../components/ui/button"; shadcn/ui expects it.
      '@': path.resolve(import.meta.dirname, './src'),
    },
  },
  server: {
    // Keycloak only redirects back to http://localhost:5173, so never fall back to another port.
    port: 5173,
    strictPort: true,
    proxy: {
      // The browser calls /v1/... on its own origin; Vite forwards it to the API, so no CORS is needed.
      '/v1': 'http://localhost:8080',
    },
  },
  test: {
    // A simulated browser (DOM) in Node, so components can render without a real browser.
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    // Test files sit next to the code they test: Foo.tsx + Foo.test.tsx.
    include: ['src/**/*.test.{ts,tsx}'],
  },
})
