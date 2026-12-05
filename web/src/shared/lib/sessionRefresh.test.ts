import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { api } from '@/shared/api/http'
import { keepSessionAlive } from './sessionRefresh'
import { session } from './session'

vi.mock('@/shared/api/http', () => ({ api: vi.fn() }))

beforeEach(() => {
  vi.useFakeTimers()
  sessionStorage.clear()
})
afterEach(() => {
  vi.useRealTimers()
  vi.clearAllMocks()
})

test('đang đăng nhập thì đổi sang token mới trước khi token cũ hết hạn', async () => {
  vi.mocked(api).mockResolvedValue({ accessToken: 'moi' })
  session.start('cu')
  const stop = keepSessionAlive()

  await vi.advanceTimersByTimeAsync(20 * 60 * 1000)

  expect(api).toHaveBeenCalledWith('/auth/refresh', { method: 'POST' })
  expect(session.token()).toBe('moi')
  stop()
})

test('chưa đăng nhập thì không gọi', async () => {
  const stop = keepSessionAlive()

  await vi.advanceTimersByTimeAsync(20 * 60 * 1000)

  expect(api).not.toHaveBeenCalled()
  stop()
})
