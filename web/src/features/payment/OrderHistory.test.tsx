import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import { api } from '@/shared/api/http'
import { OrderHistory } from './OrderHistory'
import type { Order, OrderPage } from './types'

vi.mock('@/shared/api/http', async (original) => ({ ...(await original<object>()), api: vi.fn() }))

afterEach(() => {
  cleanup()
  vi.clearAllMocks()
})

const order = (values: Partial<Order>): Order => ({
  id: 'o1', courseId: 'c1', courseTitle: 'Java cơ bản', priceVnd: 200000, discountVnd: 0,
  amountVnd: 200000, couponCode: null, status: 'PAID', createdAt: '2026-12-07T08:00:00Z', ...values,
})
const page = (items: Order[], total = items.length, number = 0): OrderPage => ({ items, page: number, size: 10, total })

function renderHistory() {
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <MemoryRouter>
        <OrderHistory />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

test('bảng đơn hiện khóa, số tiền và trạng thái', async () => {
  vi.mocked(api).mockResolvedValue(page([
    order({ id: 'o1' }),
    order({ id: 'o2', courseTitle: 'Python', status: 'FAILED', amountVnd: 90000 }),
    order({ id: 'o3', courseTitle: 'Go', status: 'EXPIRED' }),
  ]))
  renderHistory()

  expect(await screen.findByText('Java cơ bản')).toBeTruthy()
  expect(screen.getByText('Đã thanh toán')).toBeTruthy()
  expect(screen.getByText('Thất bại')).toBeTruthy()
  expect(screen.getByText('Hết hạn')).toBeTruthy()
  expect(screen.getByText(/90\.000\s?₫/)).toBeTruthy()
  expect(api).toHaveBeenCalledWith('/orders/mine?page=0&size=10')
})

test('đơn đang chờ có đường quay lại thanh toán', async () => {
  vi.mocked(api).mockResolvedValue(page([order({ id: 'o9', status: 'PENDING' })]))
  renderHistory()

  const link = await screen.findByRole('link', { name: 'Thanh toán' })
  expect(link.getAttribute('href')).toBe('/checkout/c1?orderId=o9')
})

test('chưa có đơn thì báo rỗng', async () => {
  vi.mocked(api).mockResolvedValue(page([]))
  renderHistory()

  expect(await screen.findByText('Bạn chưa có đơn hàng nào')).toBeTruthy()
})

test('phân trang gọi trang kế', async () => {
  vi.mocked(api).mockResolvedValue(page([order({})], 25))
  renderHistory()
  await screen.findByText('Java cơ bản')
  fireEvent.click(screen.getByRole('button', { name: 'Trang sau' }))

  await screen.findByText('2 / 3')
  expect(api).toHaveBeenCalledWith('/orders/mine?page=1&size=10')
})
