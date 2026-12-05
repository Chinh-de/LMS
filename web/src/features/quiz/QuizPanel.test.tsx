import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { api } from '@/shared/api/http'
import { QuizPanel } from './QuizPanel'

vi.mock('@/shared/api/http', async (original) => ({ ...(await original<object>()), api: vi.fn() }))
vi.mock('@/shared/api/ai', () => ({ useAiAvailable: () => false }))

afterEach(() => {
  cleanup()
  vi.clearAllMocks()
})

const summary: Record<string, unknown> = {
  title: 'Giữa kỳ', durationMinutes: 15, questionCount: 10, passPercent: 70,
  attemptsAllowed: 2, attemptsUsed: 0, grade: null, passed: false, inProgress: false, opensAt: null, closesAt: null,
}

function renderPanel(values: Record<string, unknown>) {
  vi.mocked(api).mockResolvedValue({ ...summary, ...values })
  render(
    <QueryClientProvider client={new QueryClient()}>
      <QuizPanel courseId="c1" quizId="q1" onGraded={() => {}} />
    </QueryClientProvider>,
  )
}

test('trước khi làm thấy thời gian, số câu, điểm đạt và số lượt còn lại', async () => {
  renderPanel({})

  expect(await screen.findByText('10 câu, 15 phút, đạt từ 70%. Còn 2/2 lượt.')).toBeTruthy()
  expect(screen.getByRole('button', { name: 'Bắt đầu làm bài' })).toBeTruthy()
})

test('hết lượt thì không còn nút làm bài', async () => {
  renderPanel({ attemptsUsed: 2, grade: 40 })

  expect(await screen.findByText(/Bạn đã dùng hết lượt/)).toBeTruthy()
  expect(screen.queryByRole('button', { name: /làm/ })).toBeNull()
})

test('đã nộp thì thấy điểm và đạt hay chưa', async () => {
  renderPanel({ attemptsUsed: 1, grade: 80, passed: true })

  expect(await screen.findByText('Điểm của bạn: 80%, đạt.')).toBeTruthy()
})

test('chưa đến giờ mở thì không có nút làm bài', async () => {
  renderPanel({ opensAt: new Date(Date.now() + 3_600_000).toISOString() })

  expect(await screen.findByText('Bài kiểm tra chưa mở.')).toBeTruthy()
  expect(screen.queryByRole('button', { name: /làm/i })).toBeNull()
})

test('mở trang trước giờ mở thì tới giờ tự hiện nút làm bài', async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true })
  renderPanel({ opensAt: new Date(Date.now() + 60_000).toISOString() })
  await screen.findByText('Bài kiểm tra chưa mở.')

  await vi.advanceTimersByTimeAsync(61_000)

  expect(await screen.findByRole('button', { name: 'Bắt đầu làm bài' })).toBeTruthy()
  vi.useRealTimers()
})

test('sắp đóng mà không đủ thời gian làm bài thì cảnh báo', async () => {
  renderPanel({ closesAt: new Date(Date.now() + 5 * 60_000).toISOString() })

  expect(await screen.findByText(/Chỉ còn 5 phút trước giờ đóng/)).toBeTruthy()
})

test('đã đóng thì không làm được nữa', async () => {
  renderPanel({ closesAt: new Date(Date.now() - 60_000).toISOString(), attemptsUsed: 1, grade: 50 })

  expect(await screen.findByText('Bài kiểm tra đã đóng.')).toBeTruthy()
})

test('đang có lượt dở thì mời làm tiếp', async () => {
  renderPanel({ attemptsUsed: 1, inProgress: true })

  expect(await screen.findByRole('button', { name: 'Làm tiếp' })).toBeTruthy()
})
