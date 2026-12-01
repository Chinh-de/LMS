import { expect, test } from '@playwright/test'

// Chỉ chạy khi API được cấu hình AI (E2E_AI=1). Trỏ LMS_AI_BASE_URL tới máy chủ giả thì không tốn phí.
test.skip(!process.env.E2E_AI, 'cần API đã bật AI')

test('giảng viên soạn câu nháp bằng AI, học viên tóm tắt bài đọc', async ({ browser }) => {
  const password = process.env.SEED_PASSWORD ?? ''
  const open = async (email: string) => {
    const page = await (await browser.newContext()).newPage()
    await page.goto('/login')
    await page.getByLabel('Email').fill(email)
    await page.getByLabel('Mật khẩu').fill(password)
    await page.getByRole('button', { name: 'Đăng nhập' }).click()
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
    return page
  }

  const teacher = await open('giangvien@lms.test')
  await teacher.getByRole('link', { name: /Kiến trúc phần mềm \(demo\)/ }).first().click()
  await teacher.getByRole('button', { name: 'Câu hỏi' }).click()
  await teacher.getByLabel('Chủ đề của câu nháp').fill('AI thử')
  await teacher.getByLabel('Lấy nội dung từ bài đọc').selectOption({ index: 1 })
  await teacher.getByRole('button', { name: 'Soạn câu nháp' }).click()
  const drafts = teacher.getByRole('list', { name: 'Câu nháp' })
  await expect(drafts.getByText('(đúng)')).toBeVisible({ timeout: 60_000 })
  await drafts.getByRole('button', { name: 'Bỏ', exact: true }).first().click()
  await expect(drafts).toHaveCount(0)

  const student = await open('hocvien@lms.test')
  await student.getByRole('listitem').filter({ has: student.getByRole('heading', { name: 'Kiến trúc phần mềm (demo)' }) })
    .first().getByRole('link', { name: /Học tiếp|Xem lại/ }).click()
  await student.getByRole('link', { name: /Kiến trúc phần mềm là gì/ }).click()
  await student.getByRole('button', { name: 'Tóm tắt bài này bằng AI' }).click()
  await expect(student.getByText('Nội dung do AI tạo')).toBeVisible({ timeout: 60_000 })
})
