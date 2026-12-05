import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { api } from '@/shared/api/http'
import { AttemptReview } from './AttemptReview'

vi.mock('@/shared/api/http', async (original) => ({ ...(await original<object>()), api: vi.fn() }))
afterEach(cleanup)

test('xem lại bài đã nộp: thấy lựa chọn của mình, không sửa được', async () => {
  vi.mocked(api).mockResolvedValue({
    questions: [{ questionId: 'q1', type: 'SINGLE_CHOICE', text: 'MVC là gì?', options: ['Mẫu kiến trúc', 'Ngôn ngữ'] }],
    answers: { q1: { selected: [0] } },
  })
  render(<QueryClientProvider client={new QueryClient()}><AttemptReview attemptId="a1" /></QueryClientProvider>)

  const chosen = await screen.findByRole('radio', { name: 'Mẫu kiến trúc' })
  expect((chosen as HTMLInputElement).checked).toBe(true)
  expect((chosen as HTMLInputElement).disabled).toBe(true)
})
