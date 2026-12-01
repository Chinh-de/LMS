import { fileURLToPath, URL } from 'node:url'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { loadEnv } from 'vite'
import { defineConfig } from 'vitest/config'

export default defineConfig(({ mode }) => ({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
  },
  server: {
    proxy: { '/api': loadEnv(mode, process.cwd()).VITE_API_PROXY_TARGET ?? 'http://localhost:8080' },
  },
  // e2e/ chạy bằng Playwright (pnpm e2e), không phải Vitest
  test: { environment: 'jsdom', include: ['src/**/*.test.{ts,tsx}'] },
}))
