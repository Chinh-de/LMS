import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { safeReturnTo } from '@/shared/lib/returnTo'
import { session } from '@/shared/lib/session'
import { App } from './App'

const reply = (status: number, body: unknown) => Promise.resolve(new Response(JSON.stringify(body), { status }))

beforeEach(() => {
  sessionStorage.clear()
  window.history.pushState({}, '', '/courses')
})
afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

test('chưa đăng nhập thì về trang đăng nhập và nhớ trang đang mở', async () => {
  render(<App />)

  await screen.findByRole('heading', { name: 'Đăng nhập' })
  expect(window.location.search).toBe('?returnTo=%2Fcourses')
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

test('chỉ quay lại đường dẫn nội bộ sau khi đăng nhập', () => {
  expect(safeReturnTo('/learn/1?lesson=2')).toBe('/learn/1?lesson=2')
  for (const hostile of ['https://xau.example', '//xau.example', '/\\xau.example', null]) {
    expect(safeReturnTo(hostile)).toBe('/courses')
  }
})
