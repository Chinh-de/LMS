/* global process */
// Chụp lại ảnh minh họa của trang giới thiệu từ khóa demo thật.
// Chạy: SEED_PASSWORD=... node e2e/landing-shots.mjs (cần web và API đang chạy, đã nạp dữ liệu demo)
import { chromium } from '@playwright/test'
import { mkdirSync } from 'node:fs'

const base = process.env.E2E_BASE_URL ?? 'http://localhost:5180'
const course = process.env.DEMO_COURSE ?? 'Kiến trúc phần mềm (demo)'
const browser = await chromium.launch({ channel: process.env.E2E_CHANNEL })
mkdirSync('public/landing', { recursive: true })

async function open(email) {
  const page = await (await browser.newContext({ baseURL: base, viewport: { width: 1280, height: 800 } })).newPage()
  await page.goto('/login')
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Mật khẩu').fill(process.env.SEED_PASSWORD)
  await page.getByRole('button', { name: 'Đăng nhập' }).click()
  await page.getByRole('heading', { level: 1 }).waitFor()
  return page
}

const student = await open('hocvien@lms.test')
await student.getByRole('listitem').filter({ has: student.getByRole('heading', { name: course }) })
  .first().getByRole('link').click()
await student.getByRole('article').waitFor()
await student.waitForLoadState('networkidle')
// Tua vào giữa video để ảnh không chỉ là khung đen
await student.locator('video').evaluate(async (video) => {
  if (video.readyState < 1) await new Promise((done) => video.addEventListener('loadedmetadata', done, { once: true }))
  video.muted = true
  video.currentTime = video.duration / 2
  await new Promise((done) => video.addEventListener('seeked', done, { once: true }))
})
await student.screenshot({ path: 'public/landing/hoc-bai.png' })

const teacher = await open('giangvien@lms.test')
await teacher.getByRole('link', { name: new RegExp(course.replace(/[()]/g, '\\$&')) }).first().click()
await teacher.getByRole('navigation', { name: 'Quản lý khóa' }).waitFor()
await teacher.waitForLoadState('networkidle')
await teacher.screenshot({ path: 'public/landing/soan-khoa.png' })

await browser.close()
