import { expect, test, type Browser, type Page } from '@playwright/test'
import { execFileSync } from 'node:child_process'
import { mkdtempSync, readFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const password = process.env.SEED_PASSWORD ?? ''
const title = `Khóa E2E ${Date.now()}`
const shots = process.env.E2E_SHOTS ?? 'test-results/shots'

async function signIn(browser: Browser, email: string, home: string, width = 1440) {
  const context = await browser.newContext({ viewport: { width, height: 900 } })
  const page = await context.newPage()
  const problems: string[] = []
  page.on('pageerror', (error) => problems.push(error.message))
  await page.goto('/login')
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Mật khẩu').fill(password)
  await page.getByRole('button', { name: 'Đăng nhập' }).click()
  await expect(page.getByRole('heading', { level: 1, name: home })).toBeVisible()
  return { page, problems }
}

async function snapshot(page: Page, name: string) {
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)
  expect(overflow, `${name} bị cuộn ngang`).toBeLessThanOrEqual(0)
  await page.screenshot({ path: `${shots}/${name}.png`, fullPage: true })
}

function makeVideo(): string {
  const file = join(mkdtempSync(join(tmpdir(), 'lms-e2e-')), 'bai-giang.mp4')
  execFileSync('ffmpeg', ['-loglevel', 'error', '-y', '-f', 'lavfi', '-i', 'testsrc2=size=640x360:rate=25',
    '-f', 'lavfi', '-i', 'sine', '-t', '8', '-c:v', 'libx264', '-preset', 'ultrafast', '-pix_fmt', 'yuv420p', '-c:a', 'aac', file])
  return file
}

async function addLesson(page: Page, name: string, type: string, fill: () => Promise<void>) {
  await page.getByRole('button', { name: 'Thêm bài' }).click()
  await page.getByLabel('Tên bài').fill(name)
  await page.getByLabel('Loại bài').selectOption(type)
  await fill()
  await page.getByRole('button', { name: 'Lưu bài' }).click()
  await expect(page.getByRole('listitem').filter({ hasText: name }).first()).toBeVisible()
}

test('giảng viên soạn khóa, học viên học xong và nhận chứng chỉ', async ({ browser }) => {
  expect(password, 'đặt biến SEED_PASSWORD').not.toBe('')
  const teacher = await signIn(browser, 'giangvien@lms.test', 'Khóa tôi dạy')
  const t = teacher.page

  await t.getByLabel('Tên khóa học').fill(title)
  await t.getByRole('button', { name: 'Tạo khóa' }).click()
  await expect(t.getByRole('heading', { level: 1, name: title })).toBeVisible()
  const courseId = t.url().split('/').pop()!

  // Ngân hàng câu hỏi và bài kiểm tra
  await t.getByRole('button', { name: 'Câu hỏi' }).click()
  await t.getByRole('button', { name: 'Thêm câu hỏi' }).click()
  await t.getByLabel('Chủ đề').fill('Nhập môn')
  await t.getByLabel('Loại câu').selectOption('SHORT_ANSWER')
  await t.getByLabel('Nội dung câu hỏi').fill('Viết tắt của Model View Controller là gì?')
  await t.getByLabel('Đáp án chấp nhận, mỗi dòng một đáp án').fill('MVC')
  await t.getByRole('button', { name: 'Lưu câu hỏi' }).click()
  await expect(t.getByText('Nhập môn, Dễ, Điền ngắn')).toBeVisible()

  await t.getByRole('button', { name: 'Kiểm tra', exact: true }).click()
  await t.getByLabel('Tên bài kiểm tra').fill('Kiểm tra cuối khóa')
  await t.getByLabel('Chủ đề').fill('Nhập môn')
  await t.getByRole('button', { name: 'Tạo bài kiểm tra' }).click()
  await expect(t.getByText('1 câu, 15 phút')).toBeVisible()

  // Nội dung: bài đọc, video tải lên, bài kiểm tra
  await t.getByRole('button', { name: 'Nội dung' }).click()
  await t.getByLabel('Chương mới').fill('Chương 1')
  await t.getByRole('button', { name: 'Thêm chương' }).click()
  await addLesson(t, 'Bài đọc mở đầu', 'ARTICLE', () => t.getByLabel('Nội dung (Markdown)').fill('## Chào bạn\n\nĐây là bài đầu tiên.'))
  await addLesson(t, 'Video bài giảng', 'VIDEO', async () => {
    await t.getByLabel('File MP4').setInputFiles(makeVideo())
    await expect(t.getByText('bai-giang.mp4: File đã sẵn sàng')).toBeVisible({ timeout: 120_000 })
  })
  await addLesson(t, 'Làm bài kiểm tra', 'QUIZ', async () => {
    await t.getByLabel('Bài kiểm tra').selectOption({ label: 'Kiểm tra cuối khóa' })
  })
  await snapshot(t, 'giang-vien-soan-khoa')
  await t.getByRole('button', { name: 'Xuất bản' }).click()
  await expect(t.getByText('Đã xuất bản, học viên đang nhìn thấy.')).toBeVisible()

  // Học viên trên màn hình điện thoại
  const student = await signIn(browser, 'hocvien@lms.test', 'Khóa của tôi', 375)
  const s = student.page
  await snapshot(s, 'hoc-vien-khoa-cua-toi-375')
  await s.getByRole('link', { name: 'Khám phá' }).click()
  await snapshot(s, 'hoc-vien-kham-pha-375')
  await s.getByLabel('Tìm khóa học').fill(title)
  await s.getByRole('button', { name: 'Tìm', exact: true }).click()
  const card = s.getByRole('listitem').filter({ has: s.getByRole('heading', { name: title }) })
  await card.getByRole('link', { name: 'Xem khóa học' }).click()
  await expect(s.getByText('Nội dung khóa học (3 bài)')).toBeVisible()
  await snapshot(s, 'hoc-vien-gioi-thieu-khoa-375')
  await s.getByRole('button', { name: 'Đăng ký học' }).click()
  await expect(s).toHaveURL(new RegExp(`/learn/${courseId}`))

  await expect(s.getByRole('heading', { level: 2, name: 'Chào bạn' })).toBeVisible()
  await expect(s.getByText('Hoàn thành bài trước để mở').first()).toBeVisible()
  await s.getByRole('button', { name: 'Đánh dấu đã học xong' }).click()
  await expect(s.getByText('Bạn đã hoàn thành bài này.')).toBeVisible()

  // Video: phát thật qua HLS và đợi server tính đủ 80%
  await s.getByRole('link', { name: /Video bài giảng/ }).click()
  const video = s.locator('video')
  await expect(video).toBeVisible()
  await expect.poll(() => video.evaluate((v: HTMLVideoElement) => v.readyState), { timeout: 60_000 }).toBeGreaterThanOrEqual(1)
  await video.evaluate((v: HTMLVideoElement) => {
    v.muted = true
    return v.play()
  })
  await expect.poll(() => video.evaluate((v: HTMLVideoElement) => v.ended), { timeout: 60_000 }).toBe(true)
  await expect(s.getByText('Bạn đã hoàn thành bài này.')).toBeVisible()
  await snapshot(s, 'hoc-vien-video-375')

  await s.getByRole('link', { name: /Làm bài kiểm tra/ }).click()
  await s.getByRole('button', { name: 'Bắt đầu hoặc làm tiếp' }).click()
  await s.getByRole('textbox', { name: 'Viết tắt của Model View Controller là gì?' }).fill('mvc')
  await expect(s.getByText('Đã lưu')).toBeVisible()
  await snapshot(s, 'hoc-vien-lam-bai-375')
  await s.getByRole('button', { name: 'Nộp bài' }).click()
  await expect(s.getByText('Bạn được 100%')).toBeVisible()
  await expect(s.getByRole('progressbar', { name: 'Tiến độ khóa học' })).toHaveAttribute('aria-valuenow', '100')

  // Hỏi đáp, rồi chứng chỉ
  await s.getByRole('textbox', { name: 'Đặt câu hỏi về bài này' }).fill('Thầy cho em hỏi thêm ạ?')
  await s.getByRole('button', { name: 'Gửi' }).first().click()
  await expect(s.getByText('Thầy cho em hỏi thêm ạ?')).toBeVisible()

  await s.getByRole('link', { name: 'Khóa của tôi' }).click()
  const mine = s.getByRole('listitem').filter({ has: s.getByRole('heading', { name: title }) }).first()
  const downloading = s.waitForEvent('download')
  await mine.getByRole('button', { name: 'Tải chứng chỉ' }).click()
  const certificate = await (await downloading).path()
  expect(readFileSync(certificate).subarray(0, 5).toString()).toBe('%PDF-')

  await s.getByRole('link', { name: 'Lịch sử làm bài' }).click()
  await expect(s.getByText('100%, đạt').first()).toBeVisible()
  await snapshot(s, 'hoc-vien-lich-su-375')
  await s.getByRole('link', { name: /Tài khoản của/ }).click()
  await s.getByRole('button', { name: 'Lưu họ tên' }).click()
  await expect(s.getByText('Đã lưu họ tên.')).toBeVisible()
  await snapshot(s, 'hoc-vien-tai-khoan-375')

  await s.getByRole('link', { name: /Thông báo/ }).click()
  await expect(s.getByText('Bạn đã hoàn thành khóa học').first()).toBeVisible()
  await snapshot(s, 'hoc-vien-thong-bao-375')

  // Báo cáo của giảng viên
  await t.getByRole('button', { name: 'Báo cáo' }).click()
  await expect(t.getByRole('cell', { name: 'hocvien@lms.test' })).toBeVisible()
  await t.getByLabel('Tìm theo tên hoặc email').fill('khong-co-ai')
  await expect(t.getByText('Không tìm thấy học viên')).toBeVisible()
  await t.getByLabel('Tìm theo tên hoặc email').fill('hoc vien')
  await expect(t.getByRole('cell', { name: 'hocvien@lms.test' })).toBeVisible()
  await snapshot(t, 'giang-vien-bao-cao')

  // Giảng viên trả lời câu hỏi ngay trong trang khóa, không cần đăng ký học
  await t.goto(`/teach/${courseId}?tab=discussion`)
  await t.getByLabel('Bài học').selectOption({ label: 'Làm bài kiểm tra' })
  await expect(t.getByText('Thầy cho em hỏi thêm ạ?')).toBeVisible()
  await t.getByText('Trả lời', { exact: true }).click()
  await t.getByRole('textbox', { name: 'Câu trả lời của bạn' }).fill('Em cứ hỏi nhé.')
  await t.getByRole('button', { name: 'Gửi' }).last().click()
  await expect(t.getByText('Em cứ hỏi nhé.')).toBeVisible()
  await snapshot(t, 'giang-vien-hoi-dap')
  await t.goto('/my-courses')
  await expect(t.getByText('403: Tài khoản của bạn không dùng được trang này')).toBeVisible()

  // Trợ giảng: phân công rồi chỉ thấy chấm bài và hỏi đáp
  await t.goto(`/teach/${courseId}?tab=settings`)
  await t.getByLabel('Email').fill('trogiang@lms.test')
  await t.getByRole('button', { name: 'Thêm', exact: true }).click()
  await expect(t.getByText(/trogiang@lms.test/)).toBeVisible()
  const assistant = await signIn(browser, 'trogiang@lms.test', 'Khóa của tôi')
  const a = assistant.page
  await a.getByRole('link', { name: 'Khóa tôi hỗ trợ' }).click()
  await a.getByRole('link', { name: new RegExp(title) }).click()
  await expect(a.getByRole('navigation', { name: 'Quản lý khóa' }).getByRole('button')).toHaveText(['Bài tập', 'Hỏi đáp'])
  await expect(a.getByRole('button', { name: 'Tạm ẩn khóa' })).toHaveCount(0)
  await snapshot(a, 'tro-giang')

  const admin = await signIn(browser, 'admin@lms.test', 'Tổng quan hệ thống')
  await expect(admin.page.getByText('Tài khoản theo vai trò')).toBeVisible()
  await snapshot(admin.page, 'quan-tri-tong-quan')
  // Tạo rồi xóa danh mục, cả hai phải hiện trong nhật ký
  const category = `Danh mục E2E ${Date.now()}`
  await admin.page.getByRole('link', { name: 'Danh mục' }).click()
  await admin.page.getByLabel('Tên danh mục mới').fill(category)
  await admin.page.getByRole('button', { name: 'Thêm' }).click()
  admin.page.on('dialog', (dialog) => void dialog.accept())
  await admin.page.getByRole('listitem').filter({ hasText: category }).getByRole('button', { name: 'Xóa' }).click()
  await expect(admin.page.getByText(category)).toHaveCount(0)
  await expect(async () => {
    await admin.page.goto('/admin/audit-log')
    await expect(admin.page.getByText(`Xóa danh mục ${category}`)).toBeVisible({ timeout: 2000 })
  }).toPass({ timeout: 30_000 })
  await snapshot(admin.page, 'quan-tri-nhat-ky')
  await admin.page.getByRole('link', { name: 'Người dùng' }).click()
  await expect(admin.page.getByText('Danh sách tài khoản')).toBeVisible()
  await snapshot(admin.page, 'quan-tri-nguoi-dung')

  await t.goto('/teach')
  await expect(t.getByText('Đăng ký mới theo tháng')).toBeVisible()
  await snapshot(t, 'giang-vien-tong-quan')
  await t.goto(`/teach/${courseId}`)

  // Khách: landing page, tìm khóa và xem giới thiệu mà không đăng nhập
  for (const width of [375, 768, 1440]) {
    const guest = await (await browser.newContext({ viewport: { width, height: 900 } })).newPage()
    await guest.goto('/')
    await expect(guest.getByRole('heading', { name: 'Khóa đang mở' })).toBeVisible()
    await snapshot(guest, `landing-${width}`)
    await guest.getByRole('link', { name: 'Xem khóa học' }).first().click()
    await guest.getByLabel('Tìm khóa học').fill(title)
    await guest.getByRole('button', { name: 'Tìm', exact: true }).click()
    await guest.getByRole('link', { name: title }).click()
    await expect(guest.getByRole('link', { name: 'Đăng nhập để đăng ký' })).toBeVisible()
    await snapshot(guest, `khach-gioi-thieu-khoa-${width}`)
    await guest.context().close()
  }

  // Ẩn khóa vừa tạo để danh mục công khai không đầy khóa thử
  await t.goto(`/teach/${courseId}`)
  await t.getByRole('button', { name: 'Tạm ẩn khóa' }).click()
  await expect(t.getByRole('button', { name: 'Xuất bản' })).toBeVisible()

  expect([...teacher.problems, ...student.problems, ...assistant.problems, ...admin.problems], 'lỗi JavaScript trên trang').toEqual([])
})
