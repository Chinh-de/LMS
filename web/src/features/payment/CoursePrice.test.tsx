import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { api, ApiError } from '@/shared/api/http'
import { CoursePrice } from './CoursePrice'

vi.mock('@/shared/api/http', async (original) => ({ ...(await original<object>()), api: vi.fn() }))

afterEach(() => {
  cleanup()
  vi.clearAllMocks()
})

function renderPrice() {
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <CoursePrice courseId="c1" />
    </QueryClientProvider>,
  )
}

test('giá 0 hiện Miễn phí', async () => {
  vi.mocked(api).mockResolvedValue({ amountVnd: 0 })
  renderPrice()

  expect(await screen.findByText('Miễn phí')).toBeTruthy()
  expect(api).toHaveBeenCalledWith('/courses/c1/price')
})

test('giá khác 0 hiện số tiền VND có dấu phân cách', async () => {
  vi.mocked(api).mockResolvedValue({ amountVnd: 199000 })
  renderPrice()

  expect(await screen.findByText(/199\.000\s?₫/)).toBeTruthy()
})

test('không tải được giá thì báo, không hiện Miễn phí nhầm', async () => {
  vi.mocked(api).mockRejectedValue(new ApiError(500, 'unknown', 'Có lỗi xảy ra.'))
  renderPrice()

  expect(await screen.findByText('Không tải được giá khóa.')).toBeTruthy()
  expect(screen.queryByText('Miễn phí')).toBeNull()
})
