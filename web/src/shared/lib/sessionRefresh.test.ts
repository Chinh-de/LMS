import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { api } from '@/shared/api/http'
import { keepSessionAlive } from './sessionRefresh'
import { session } from './session'

vi.mock('@/shared/api/http', () => ({ api: vi.fn() }))

/** JWT giả chỉ cần phần thân có exp (giây). */
const tokenExpiringIn = (ms: number) =>
  `h.${btoa(JSON.stringify({ exp: Math.floor((Date.now() + ms) / 1000) })).replace(/=+$/, '')}.s`

beforeEach(() => {
  vi.useFakeTimers()
  sessionStorage.clear()
})
afterEach(() => {
  vi.useRealTimers()
  vi.clearAllMocks()
})

test('tải lại trang khi token sắp hết hạn thì gia hạn ngay, không đợi', async () => {
  vi.mocked(api).mockResolvedValue({ accessToken: 'moi' })
  session.start(tokenExpiringIn(5 * 60_000))
  const stop = keepSessionAlive()

  await vi.advanceTimersByTimeAsync(0)

  expect(api).toHaveBeenCalledWith('/auth/refresh', { method: 'POST' })
  expect(session.token()).toBe('moi')
  stop()
})

test('token còn lâu mới hết hạn thì chưa gọi, gần hết hạn mới gọi', async () => {
  // Token mới được cấp đúng lúc gọi, nên hạn tính từ lúc đó
  vi.mocked(api).mockImplementation(async () => ({ accessToken: tokenExpiringIn(30 * 60_000) }))
  session.start(tokenExpiringIn(30 * 60_000))
  const stop = keepSessionAlive()

  await vi.advanceTimersByTimeAsync(10 * 60_000)
  expect(api).not.toHaveBeenCalled()
  await vi.advanceTimersByTimeAsync(11 * 60_000)
  expect(api).toHaveBeenCalledTimes(1)
  stop()
})

test('đăng xuất trong lúc đang gia hạn thì không bị đăng nhập lại', async () => {
  let answer: (value: unknown) => void = () => {}
  vi.mocked(api).mockReturnValue(new Promise((resolve) => { answer = resolve }))
  session.start(tokenExpiringIn(60_000))
  const stop = keepSessionAlive()
  await vi.advanceTimersByTimeAsync(0)

  session.clear()
  answer({ accessToken: 'moi' })
  await vi.advanceTimersByTimeAsync(0)

  expect(session.token()).toBeNull()
  stop()
})

test('chưa đăng nhập thì không gọi', async () => {
  const stop = keepSessionAlive()

  await vi.advanceTimersByTimeAsync(30 * 60_000)

  expect(api).not.toHaveBeenCalled()
  stop()
})
