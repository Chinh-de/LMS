import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { api } from '@/shared/api/http'
import { StudySession } from './StudySession'

vi.mock('@/shared/api/http', async (original) => ({ ...(await original<object>()), api: vi.fn() }))

const due = [
  { id: 'card-1', front: 'apple', back: 'quả táo', box: 1 },
  { id: 'card-2', front: 'pear', back: 'quả lê', box: 3 },
]

beforeEach(() => {
  vi.mocked(api).mockImplementation(async (path: string) => {
    if (path === '/decks/d1/due') return due
    return { box: 2, dueAt: '2026-12-08T08:00:00Z' }
  })
})
afterEach(() => {
  cleanup()
  vi.clearAllMocks()
})

function renderSession() {
  render(
    <QueryClientProvider client={new QueryClient()}>
      <StudySession deckId="d1" title="Từ vựng" onClose={() => {}} />
    </QueryClientProvider>,
  )
}

test('mặt sau chỉ hiện khi lật thẻ', async () => {
  renderSession()

  expect(await screen.findByText('apple')).toBeTruthy()
  expect(screen.queryByText('quả táo')).toBeNull()
  expect(screen.queryByRole('button', { name: 'Nhớ' })).toBeNull()

  fireEvent.click(screen.getByRole('button', { name: 'Lật thẻ' }))

  expect(screen.getByText('quả táo')).toBeTruthy()
})

test('ghi kết quả rồi sang thẻ kế tiếp, hết thẻ thì báo xong', async () => {
  renderSession()

  fireEvent.click(await screen.findByRole('button', { name: 'Lật thẻ' }))
  fireEvent.click(screen.getByRole('button', { name: 'Nhớ' }))

  await waitFor(() => expect(api).toHaveBeenCalledWith('/cards/card-1/review', {
    method: 'POST',
    body: { remembered: true },
  }))
  expect(await screen.findByText('pear')).toBeTruthy()
  expect(screen.getByText('Thẻ 2 / 2, hộp 3')).toBeTruthy()

  fireEvent.click(screen.getByRole('button', { name: 'Lật thẻ' }))
  fireEvent.click(screen.getByRole('button', { name: 'Quên' }))

  await waitFor(() => expect(api).toHaveBeenCalledWith('/cards/card-2/review', {
    method: 'POST',
    body: { remembered: false },
  }))
  expect(await screen.findByText(/Đã ôn xong/)).toBeTruthy()
  expect(screen.getByText(/Nhớ 1, quên 1/)).toBeTruthy()
})

test('không có thẻ đến hạn thì nói rõ', async () => {
  vi.mocked(api).mockResolvedValue([])
  renderSession()

  expect(await screen.findByText('Không có thẻ đến hạn')).toBeTruthy()
})
