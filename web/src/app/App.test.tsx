import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { safeReturnTo } from '@/shared/lib/returnTo'
import { session } from '@/shared/lib/session'
import { App } from './App'

const reply = (status: number, body: unknown) => Promise.resolve(new Response(JSON.stringify(body), { status }))

beforeEach(() => {
  sessionStorage.clear()
  window.history.pushState({}, '', '/my-courses')
})
afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

test('chưa đăng nhập thì về trang đăng nhập và nhớ trang đang mở', async () => {
  render(<App />)

  await screen.findByRole('heading', { name: 'Đăng nhập' })
  expect(window.location.search).toBe('?returnTo=%2Fmy-courses')
})

test('đăng nhập sai hiện thông báo của server', async () => {
  vi.stubGlobal('fetch', () => reply(401, { code: 'bad_credentials', detail: 'Email hoặc mật khẩu không đúng' }))
  render(<App />)

  fireEvent.change(await screen.findByLabelText('Email'), { target: { value: 'a@lms.test' } })
  fireEvent.change(screen.getByLabelText('Mật khẩu'), { target: { value: 'sai' } })
  fireEvent.click(screen.getByRole('button', { name: 'Đăng nhập' }))

  expect((await screen.findByRole('alert')).textContent).toBe('Email hoặc mật khẩu không đúng')
})

test('phiên hết hạn giữa chừng thì xóa token và quay lại trang đăng nhập', async () => {
  session.start('het-han')
  vi.stubGlobal('fetch', () => reply(401, {}))
  render(<App />)

  await screen.findByRole('heading', { name: 'Đăng nhập' })
  await waitFor(() => expect(session.token()).toBeNull())
})

function signedInAs(role: string, permissions: string[]) {
  session.start('token')
  vi.stubGlobal('fetch', (url: string) =>
    url.endsWith('/auth/me')
      ? reply(200, { id: '1', email: 'a@lms.test', displayName: 'An', role, permissions })
      : reply(200, { items: [], page: 0, size: 20, total: 0, unread: 0, usersByRole: {}, courseCount: 0 }),
  )
}

const menu = async () => {
  const nav = await screen.findByRole('navigation', { name: 'Chính' }, { timeout: 10_000 })
  await screen.findByText('An', {}, { timeout: 10_000 })
  return [...nav.querySelectorAll('a:not([href="/account"])')].slice(1).map((link) => link.textContent)
}

test.each([
  ['STUDENT', ['COURSE_ENROLL'], '/my-courses', ['Khóa của tôi', 'Khám phá', 'Lịch sử làm bài', 'Đơn hàng', 'Thông báo']],
  ['INSTRUCTOR', ['COURSE_CREATE'], '/teach', ['Khóa tôi dạy', 'Chấm bài', 'Hỏi đáp', 'Thông báo']],
  ['ADMIN', ['USER_MANAGE', 'CATEGORY_MANAGE', 'PROMOTION_MANAGE', 'REVIEW_MODERATE'], '/admin/overview', ['Tổng quan', 'Người dùng', 'Phân quyền', 'Danh mục', 'Mã giảm giá', 'Đánh giá', 'Nhật ký']],
])('%s có trang đầu và menu riêng', async (role, permissions, home, links) => {
  signedInAs(role, permissions)
  window.history.pushState({}, '', '/home')
  render(<App />)

  await waitFor(() => expect(window.location.pathname).toBe(home), { timeout: 10_000 })
  await waitFor(async () => expect(await menu()).toEqual(links), { timeout: 10_000 })
}, 30_000)

test('gõ thẳng địa chỉ không đúng quyền thì bị chặn', async () => {
  signedInAs('STUDENT', ['COURSE_ENROLL'])
  window.history.pushState({}, '', '/admin/users')
  render(<App />)

  await screen.findByText('403: Tài khoản của bạn không dùng được trang này', {}, { timeout: 10_000 })
}, 30_000)

test('khách xem được danh mục khóa học mà không phải đăng nhập', async () => {
  vi.stubGlobal('fetch', (url: string) =>
    reply(200, url.includes('/categories') || url.includes('/subjects') ? [] : { items: [], page: 0, size: 9, total: 0 }),
  )
  window.history.pushState({}, '', '/courses')
  render(<App />)

  await screen.findByText('Chưa có khóa học nào được xuất bản', {}, { timeout: 10_000 })
  expect(window.location.pathname).toBe('/courses')
}, 30_000)

test('chỉ quay lại đường dẫn nội bộ sau khi đăng nhập', () => {
  expect(safeReturnTo('/learn/1?lesson=2')).toBe('/learn/1?lesson=2')
  for (const hostile of ['https://xau.example', '//xau.example', '/\\xau.example', null]) {
    expect(safeReturnTo(hostile)).toBe('/home')
  }
})
