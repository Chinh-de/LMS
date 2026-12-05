import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { api } from '@/shared/api/http'
import { uploadFile } from '@/shared/api/media'
import { SubmissionForm } from './SubmissionForm'

vi.mock('@/shared/api/http', async (original) => ({ ...(await original<object>()), api: vi.fn() }))
vi.mock('@/shared/api/media', () => ({ uploadFile: vi.fn(), openAsset: vi.fn() }))

beforeEach(() => {
  URL.createObjectURL = vi.fn(() => 'blob:x')
  URL.revokeObjectURL = vi.fn()
  vi.mocked(api).mockResolvedValue(undefined)
  vi.mocked(uploadFile).mockImplementation(async (_course, file) => ({ assetId: `id-${file.name}`, status: 'READY' }))
})
afterEach(() => {
  cleanup()
  vi.clearAllMocks()
})

const future = new Date(Date.now() + 3_600_000).toISOString()
const pdf = (name: string) => new File(['x'], name, { type: 'application/pdf' })

function renderForm(files: { assetId: string; name: string }[], dueAt = future) {
  const work = { dueAt, text: 'Bài cũ', files, submittedAt: null, score: null, comment: null }
  render(
    <QueryClientProvider client={new QueryClient()}>
      <SubmissionForm courseId="c1" assignmentId="a1" work={work} onSubmitted={() => {}} />
    </QueryClientProvider>,
  )
}

test('file mới được thêm vào, không thay file đã nộp', async () => {
  renderForm([{ assetId: 'old-1', name: 'a.pdf' }, { assetId: 'old-2', name: 'b.pdf' }])

  fireEvent.change(screen.getByLabelText('Thêm file'), { target: { files: [pdf('c.pdf')] } })
  await screen.findByText('c.pdf')
  fireEvent.click(screen.getByRole('button', { name: 'Nộp bài' }))

  await waitFor(() => expect(api).toHaveBeenCalledWith('/assignments/a1/submission', expect.objectContaining({
    method: 'PUT',
    body: { text: 'Bài cũ', files: [{ assetId: 'old-1', name: 'a.pdf' }, { assetId: 'old-2', name: 'b.pdf' }, { assetId: 'id-c.pdf', name: 'c.pdf' }] },
  })))
})

test('gỡ được từng file', async () => {
  renderForm([{ assetId: 'old-1', name: 'a.pdf' }, { assetId: 'old-2', name: 'b.pdf' }])

  fireEvent.click(screen.getByRole('button', { name: 'Gỡ a.pdf' }))

  expect(screen.queryByText('a.pdf')).toBeNull()
  expect(screen.getByText('b.pdf')).toBeTruthy()
})

test('quá 5 file thì báo lỗi và không tải lên', () => {
  renderForm([1, 2, 3, 4].map((i) => ({ assetId: `old-${i}`, name: `${i}.pdf` })))

  fireEvent.change(screen.getByLabelText('Thêm file'), { target: { files: [pdf('x.pdf'), pdf('y.pdf')] } })

  expect(screen.getByRole('alert').textContent).toContain('Tối đa 5 file')
  expect(uploadFile).not.toHaveBeenCalled()
})

test('quá hạn thì không nộp được nhưng vẫn xem được bài đã nộp', () => {
  renderForm([{ assetId: 'old-1', name: 'a.pdf' }], new Date(Date.now() - 60_000).toISOString())

  expect(screen.getByText(/Đã quá hạn nộp/)).toBeTruthy()
  expect(screen.queryByRole('button', { name: /Nộp/ })).toBeNull()
  expect(screen.getByText('Bài cũ')).toBeTruthy()
  expect(screen.getByRole('button', { name: 'a.pdf' })).toBeTruthy()
})
