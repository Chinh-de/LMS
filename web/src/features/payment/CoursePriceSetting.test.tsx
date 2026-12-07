import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { api, ApiError } from '@/shared/api/http'
import { CoursePriceSetting } from './CoursePriceSetting'

vi.mock('@/shared/api/http', async (original) => ({ ...(await original<object>()), api: vi.fn() }))

afterEach(() => {
  cleanup()
  vi.clearAllMocks()
})

function renderSetting(current = 0) {
  vi.mocked(api).mockResolvedValue({ amountVnd: current })
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <CoursePriceSetting courseId="c1" />
    </QueryClientProvider>,
  )
}

async function typeAmount(value: string) {
  const input = await screen.findByLabelText(/Giá khóa/)
  fireEvent.change(input, { target: { value } })
  fireEvent.click(screen.getByRole('button', { name: 'Lưu giá' }))
}

test('hiện giá hiện tại trong ô nhập', async () => {
  renderSetting(150000)

  expect((await screen.findByLabelText(/Giá khóa/) as HTMLInputElement).value).toBe('150000')
})

test('lưu giá hợp lệ gọi PUT với số nguyên', async () => {
  renderSetting()
  await typeAmount('250000')

  await waitFor(() => expect(api).toHaveBeenCalledWith('/courses/c1/price', { method: 'PUT', body: { amountVnd: 250000 } }))
  expect(await screen.findByText('Đã lưu giá khóa.')).toBeTruthy()
})

test('0 là miễn phí và được lưu', async () => {
  renderSetting(100000)
  await typeAmount('0')

  await waitFor(() => expect(api).toHaveBeenCalledWith('/courses/c1/price', { method: 'PUT', body: { amountVnd: 0 } }))
})

test('giá từ 1 đến 9.999 bị chặn ở web, không gọi server', async () => {
  renderSetting()
  await typeAmount('5000')

  expect(await screen.findByText('Giá phải bằng 0 (miễn phí) hoặc từ 10.000 đồng.')).toBeTruthy()
  expect(api).not.toHaveBeenCalledWith('/courses/c1/price', expect.objectContaining({ method: 'PUT' }))
})

test('ô trống bị chặn', async () => {
  renderSetting()
  await typeAmount('')

  expect(await screen.findByText('Giá phải bằng 0 (miễn phí) hoặc từ 10.000 đồng.')).toBeTruthy()
})

test('server từ chối thì hiện lý do bằng tiếng Việt', async () => {
  renderSetting()
  vi.mocked(api).mockImplementation((_path, options) =>
    options?.method === 'PUT'
      ? Promise.reject(new ApiError(403, 'forbidden', 'Bạn không có quyền đặt giá khóa này.'))
      : Promise.resolve({ amountVnd: 0 }),
  )
  await typeAmount('50000')

  expect(await screen.findByRole('alert')).toHaveProperty('textContent', 'Bạn không có quyền đặt giá khóa này.')
})
