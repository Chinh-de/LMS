import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { api } from '@/shared/api/http'
import { PaymentResult } from './PaymentResult'
import type { Order } from './types'

vi.mock('@/shared/api/http', async (original) => ({ ...(await original<object>()), api: vi.fn() }))

beforeEach(() => vi.useFakeTimers({ shouldAdvanceTime: true }))
afterEach(() => {
  cleanup()
  vi.useRealTimers()
  vi.clearAllMocks()
})

const order = (values: Partial<Order> = {}): Order => ({
  id: 'o1', courseId: 'c1', courseTitle: 'Java cơ bản', priceVnd: 200000, discountVnd: 0,
  amountVnd: 200000, couponCode: null, status: 'PENDING', createdAt: '2026-12-07T08:00:00Z', ...values,
})

function renderResult(url = '/payments/result?orderId=o1') {
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <MemoryRouter initialEntries={[url]}>
        <PaymentResult />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

const later = (ms: number) => act(() => vi.advanceTimersByTimeAsync(ms))

test('PAID hiện thành công và nút vào học', async () => {
  vi.mocked(api).mockResolvedValue(order({ status: 'PAID' }))
  renderResult()

  expect(await screen.findByText('Thanh toán thành công')).toBeTruthy()
  expect(screen.getByRole('link', { name: 'Vào học' }).getAttribute('href')).toBe('/learn/c1')
  expect(api).toHaveBeenCalledWith('/orders/o1')
})

test('FAILED hiện thất bại và cho thử lại', async () => {
  vi.mocked(api).mockResolvedValue(order({ status: 'FAILED' }))
  renderResult()

  expect(await screen.findByText('Thanh toán thất bại')).toBeTruthy()
  expect(screen.getByRole('link', { name: 'Thử lại' }).getAttribute('href')).toBe('/checkout/c1')
})

test('EXPIRED hiện hết hạn và cho mua lại', async () => {
  vi.mocked(api).mockResolvedValue(order({ status: 'EXPIRED' }))
  renderResult()

  expect(await screen.findByText('Đơn hàng đã hết hạn')).toBeTruthy()
  expect(screen.getByRole('link', { name: 'Mua lại' }).getAttribute('href')).toBe('/checkout/c1')
})

test('còn PENDING thì hỏi lại đến khi PAID', async () => {
  vi.mocked(api).mockResolvedValueOnce(order()).mockResolvedValue(order({ status: 'PAID' }))
  renderResult()

  expect(await screen.findByText('Đang chờ xác nhận thanh toán')).toBeTruthy()
  await later(3500)

  expect(await screen.findByText('Thanh toán thành công')).toBeTruthy()
})

test('PENDING mãi thì dừng hỏi sau số lần giới hạn và cho kiểm tra lại', async () => {
  vi.mocked(api).mockResolvedValue(order())
  renderResult()
  await screen.findByText('Đang chờ xác nhận thanh toán')

  await later(3000 * 20)
  const calls = vi.mocked(api).mock.calls.length
  await later(3000 * 5)

  expect(vi.mocked(api).mock.calls.length).toBe(calls)
  expect(calls).toBeLessThanOrEqual(12)
  expect(screen.getByText(/Chưa nhận được kết quả/)).toBeTruthy()

  vi.mocked(api).mockResolvedValue(order({ status: 'PAID' }))
  fireEvent.click(screen.getByRole('button', { name: 'Kiểm tra lại' }))
  expect(await screen.findByText('Thanh toán thành công')).toBeTruthy()
})

test('thiếu mã đơn thì báo, không gọi API', () => {
  renderResult('/payments/result')

  expect(screen.getByText('Thiếu mã đơn hàng')).toBeTruthy()
  expect(api).not.toHaveBeenCalled()
})
