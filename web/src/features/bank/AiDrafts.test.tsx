import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { api } from '@/shared/api/http'
import { AiDrafts } from './AiDrafts'

vi.mock('@/shared/api/http', async (original) => ({ ...(await original<object>()), api: vi.fn() }))

afterEach(() => {
  cleanup()
  vi.clearAllMocks()
})

const lessons = [
  { id: 'l1', title: 'Bài 1', markdown: 'Nội dung một' },
  { id: 'l2', title: 'Bài 2', markdown: 'Nội dung hai' },
]
const documents = [{ assetId: 'pdf-1', title: 'Đề cương.pdf' }, { assetId: 'png-1', title: 'Sơ đồ' }]

/** Trả loại file theo mã, để danh sách chỉ giữ PDF. */
function mockApi() {
  vi.mocked(api).mockImplementation(async (path: string) => {
    if (path === '/media/pdf-1') return { contentType: 'application/pdf' }
    if (path === '/media/png-1') return { contentType: 'image/png' }
    return []
  })
}

function renderDrafts(override?: { markdown: string }) {
  const sources = override ? [{ ...lessons[0], markdown: override.markdown }, lessons[1]] : lessons
  render(
    <QueryClientProvider client={new QueryClient()}>
      <AiDrafts courseId="c1" lessons={sources} documents={documents} adding={false} onAdd={() => {}} />
    </QueryClientProvider>,
  )
  fireEvent.change(screen.getByLabelText('Chủ đề của câu nháp'), { target: { value: 'MVC' } })
}

test('ghép nhiều bài đọc và tài liệu PDF đã chọn thành nguồn', async () => {
  mockApi()
  renderDrafts()

  fireEvent.click(screen.getByLabelText('Bài 1'))
  fireEvent.click(screen.getByLabelText('Bài 2'))
  fireEvent.click(await screen.findByLabelText('Đề cương.pdf'))
  fireEvent.click(screen.getByRole('button', { name: 'Soạn câu nháp' }))

  await waitFor(() => expect(api).toHaveBeenCalledWith('/courses/c1/question-drafts', expect.objectContaining({
    body: expect.objectContaining({
      sourceText: '## Bài 1\nNội dung một\n\n## Bài 2\nNội dung hai',
      assetIds: ['pdf-1'],
    }),
  })))
})

test('bài tài liệu là ảnh không có trong danh sách PDF', async () => {
  mockApi()
  renderDrafts()

  await screen.findByLabelText('Đề cương.pdf')
  expect(screen.queryByLabelText('Sơ đồ')).toBeNull()
})

test('báo số ký tự và khóa nút khi vượt giới hạn, không tự cắt', () => {
  mockApi()
  renderDrafts({ markdown: 'a'.repeat(20_001) })

  fireEvent.click(screen.getByLabelText('Bài 1'))

  expect(screen.getByText(/20\.010 \/ 20\.000 ký tự/)).toBeTruthy()
  expect(screen.getByRole('button', { name: 'Soạn câu nháp' }).hasAttribute('disabled')).toBe(true)
})
