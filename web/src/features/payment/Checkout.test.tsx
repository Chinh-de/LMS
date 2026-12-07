import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import { api, ApiError } from '@/shared/api/http'
import { Checkout } from './Checkout'
import type { Order } from './types'

vi.mock('@/shared/api/http', async (original) => ({ ...(await original<object>()), api: vi.fn() }))

afterEach(() => {
  cleanup()
  vi.clearAllMocks()
})

const order = (values: Partial<Order> = {}): Order => ({
  id: 'o1', courseId: 'c1', courseTitle: 'Java cơ bản', priceVnd: 200000, discountVnd: 50000,
  amountVnd: 150000, couponCode: 'GIAM50', status: 'PENDING', createdAt: '2026-12-07T08:00:00Z', ...values,
})

function Where() {
  const location = useLocation()
  return <p data-testid="where">{location.pathname + location.search}</p>
}

function renderCheckout(url = '/checkout/c1') {
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <MemoryRouter initialEntries={[url]}>
        <Routes>
          <Route path="/checkout/:courseId" element={<><Checkout /><Where /></>} />
          <Route path="/payments/result" element={<Where />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

function serve(handlers: Record<string, unknown>) {
  vi.mocked(api).mockImplementation((path, options) => {
    const key = `${options?.method ?? 'GET'} ${path}`
    const value = handlers[key]
    if (value instanceof Error) return Promise.reject(value)
    return value === undefined ? Promise.reject(new Error(`chưa mock ${key}`)) : Promise.resolve(value)
  })
}

const click = (name: string | RegExp) => fireEvent.click(screen.getByRole('button', { name }))

test('chưa có đơn thì hiện giá khóa và ô mã giảm giá', async () => {
  serve({ 'GET /courses/c1/price': { amountVnd: 200000 } })
  renderCheckout()

  expect(await screen.findByText(/200\.000\s?₫/)).toBeTruthy()
  expect(screen.getByLabelText('Mã giảm giá')).toBeTruthy()
})

test('tạo đơn có mã giảm giá rồi hiện giá, giảm và phải trả', async () => {
  serve({
    'GET /courses/c1/price': { amountVnd: 200000 },
    'POST /orders': { order: order(), checkoutUrl: 'http://localhost/checkout/c1?orderId=o1' },
    'GET /orders/o1': order(),
  })
  renderCheckout()
  fireEvent.change(await screen.findByLabelText('Mã giảm giá'), { target: { value: 'GIAM50' } })
  click('Tiếp tục')

  await waitFor(() => expect(api).toHaveBeenCalledWith('/orders', { method: 'POST', body: { courseId: 'c1', couponCode: 'GIAM50' } }))
  expect(await screen.findByText(/Phải trả/)).toBeTruthy()
  expect(screen.getByText(/-\s?50\.000\s?₫/)).toBeTruthy()
  expect(screen.getByText(/150\.000\s?₫/)).toBeTruthy()
  expect(screen.getByTestId('where').textContent).toBe('/checkout/c1?orderId=o1')
})

test('không nhập mã thì không gửi couponCode', async () => {
  serve({
    'GET /courses/c1/price': { amountVnd: 200000 },
    'POST /orders': { order: order({ couponCode: null, discountVnd: 0, amountVnd: 200000 }), checkoutUrl: '' },
    'GET /orders/o1': order({ couponCode: null, discountVnd: 0, amountVnd: 200000 }),
  })
  renderCheckout()
  await screen.findByLabelText('Mã giảm giá')
  click('Tiếp tục')

  await waitFor(() => expect(api).toHaveBeenCalledWith('/orders', { method: 'POST', body: { courseId: 'c1' } }))
})

test('đơn đã PAID ngay (giá cuối 0) thì chuyển tới trang kết quả', async () => {
  serve({
    'GET /courses/c1/price': { amountVnd: 200000 },
    'POST /orders': { order: order({ status: 'PAID', amountVnd: 0, discountVnd: 200000 }), checkoutUrl: '' },
  })
  renderCheckout()
  fireEvent.change(await screen.findByLabelText('Mã giảm giá'), { target: { value: 'FREE100' } })
  click('Tiếp tục')

  await waitFor(() => expect(screen.getByTestId('where').textContent).toBe('/payments/result?orderId=o1'))
})

test('cổng giả: Thanh toán thành công gọi API rồi chuyển tới kết quả', async () => {
  serve({
    'GET /orders/o1': order(),
    'POST /payments/fake/o1': order({ status: 'PAID' }),
  })
  renderCheckout('/checkout/c1?orderId=o1')
  await screen.findByRole('button', { name: 'Thanh toán thành công' })
  click('Thanh toán thành công')

  await waitFor(() => expect(api).toHaveBeenCalledWith('/payments/fake/o1', { method: 'POST', body: { success: true } }))
  await waitFor(() => expect(screen.getByTestId('where').textContent).toBe('/payments/result?orderId=o1'))
})

test('cổng giả: Thanh toán thất bại gửi success=false', async () => {
  serve({
    'GET /orders/o1': order(),
    'POST /payments/fake/o1': order({ status: 'FAILED' }),
  })
  renderCheckout('/checkout/c1?orderId=o1')
  await screen.findByRole('button', { name: 'Thanh toán thất bại' })
  click('Thanh toán thất bại')

  await waitFor(() => expect(api).toHaveBeenCalledWith('/payments/fake/o1', { method: 'POST', body: { success: false } }))
  await waitFor(() => expect(screen.getByTestId('where').textContent).toBe('/payments/result?orderId=o1'))
})

test('đơn không còn chờ thanh toán thì không có nút giả lập', async () => {
  serve({ 'GET /orders/o1': order({ status: 'PAID' }) })
  renderCheckout('/checkout/c1?orderId=o1')

  await waitFor(() => expect(screen.getByTestId('where').textContent).toBe('/payments/result?orderId=o1'))
})

test('cổng thanh toán tắt thì báo rõ', async () => {
  serve({
    'GET /courses/c1/price': { amountVnd: 200000 },
    'POST /orders': new ApiError(409, 'payment_disabled', 'x'),
  })
  renderCheckout()
  await screen.findByLabelText('Mã giảm giá')
  click('Tiếp tục')

  expect((await screen.findByRole('alert')).textContent).toBe('Thanh toán trực tuyến đang tắt. Hãy liên hệ quản trị viên.')
})

test('đã đăng ký khóa thì báo và có đường vào học', async () => {
  serve({
    'GET /courses/c1/price': { amountVnd: 200000 },
    'POST /orders': new ApiError(409, 'already_enrolled', 'x'),
  })
  renderCheckout()
  await screen.findByLabelText('Mã giảm giá')
  click('Tiếp tục')

  expect((await screen.findByRole('alert')).textContent).toBe('Bạn đã đăng ký khóa này rồi.')
  expect(screen.getByRole('link', { name: 'Vào học' }).getAttribute('href')).toBe('/learn/c1')
})

test('mã giảm giá sai hiện lý do từ server', async () => {
  serve({
    'GET /courses/c1/price': { amountVnd: 200000 },
    'POST /orders': new ApiError(422, 'coupon_invalid', 'Mã giảm giá không hợp lệ.'),
  })
  renderCheckout()
  fireEvent.change(await screen.findByLabelText('Mã giảm giá'), { target: { value: 'SAI' } })
  click('Tiếp tục')

  expect((await screen.findByRole('alert')).textContent).toBe('Mã giảm giá không hợp lệ.')
})
