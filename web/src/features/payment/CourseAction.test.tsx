import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import { api, ApiError } from '@/shared/api/http'
import { CourseAction } from './CourseAction'

vi.mock('@/shared/api/http', async (original) => ({ ...(await original<object>()), api: vi.fn() }))

afterEach(() => {
  cleanup()
  vi.clearAllMocks()
})

function renderAction() {
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <MemoryRouter>
        <CourseAction courseId="c1">
          <button>Đăng ký học</button>
        </CourseAction>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

test('khóa miễn phí giữ nút đăng ký', async () => {
  vi.mocked(api).mockResolvedValue({ amountVnd: 0 })
  renderAction()

  expect(await screen.findByRole('button', { name: 'Đăng ký học' })).toBeTruthy()
  expect(screen.queryByRole('link', { name: /Mua khóa/ })).toBeNull()
})

test('khóa trả phí thay nút đăng ký bằng nút Mua khóa dẫn tới thanh toán', async () => {
  vi.mocked(api).mockResolvedValue({ amountVnd: 199000 })
  renderAction()

  const buy = await screen.findByRole('link', { name: /Mua khóa/ })
  expect(buy.getAttribute('href')).toBe('/checkout/c1')
  expect(buy.textContent).toMatch(/199\.000\s?₫/)
  expect(screen.queryByRole('button', { name: 'Đăng ký học' })).toBeNull()
})

test('chưa biết giá thì không hiện nút đăng ký trước', () => {
  vi.mocked(api).mockReturnValue(new Promise(() => {}))
  renderAction()

  expect(screen.queryByRole('button', { name: 'Đăng ký học' })).toBeNull()
})

test('không tải được giá thì vẫn giữ nút đăng ký, server chặn nếu khóa trả phí', async () => {
  vi.mocked(api).mockRejectedValue(new ApiError(500, 'unknown', 'Có lỗi xảy ra.'))
  renderAction()

  expect(await screen.findByRole('button', { name: 'Đăng ký học' })).toBeTruthy()
})
