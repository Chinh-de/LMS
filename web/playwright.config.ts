import { defineConfig } from '@playwright/test'

// Cần hệ thống đang chạy (docker compose, profile dev), ffmpeg và biến SEED_PASSWORD
export default defineConfig({
  testDir: './e2e',
  timeout: 240_000,
  expect: { timeout: 30_000 },
  reporter: 'list',
  use: {
    baseURL: process.env.E2E_BASE_URL ?? 'http://localhost:5173',
    screenshot: 'only-on-failure',
    // Chromium kèm Playwright không giải mã được H.264; Chrome thật thì được
    channel: process.env.E2E_CHANNEL,
  },
})
