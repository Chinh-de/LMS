import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { api, ApiError } from '@/shared/api/http'
import type { CourseTree } from '@/shared/api/types'
import { ContentEditor } from './ContentEditor'

vi.mock('@/shared/api/http', async (original) => ({ ...(await original<object>()), api: vi.fn() }))
afterEach(() => {
  cleanup()
  vi.clearAllMocks()
})

const lesson = (id: string, title: string) => ({ id, title, type: 'ARTICLE', data: { markdown: 'x' }, availableFrom: null, attachments: [] })
const course = {
  id: 'c1',
  sections: [
    { id: 's1', title: 'Chương 1', lessons: [lesson('l1', 'Bài 1')] },
    { id: 's2', title: 'Chương 2', lessons: [lesson('l2', 'Bài 2')] },
  ],
} as unknown as CourseTree

function renderEditor() {
  render(<QueryClientProvider client={new QueryClient()}><ContentEditor course={course} /></QueryClientProvider>)
}

test('chương đầu đưa xuống được, chương cuối đưa lên được', () => {
  renderEditor()

  expect(screen.getByRole('button', { name: 'Đưa Chương 1 xuống' })).toBeTruthy()
  expect(screen.queryByRole('button', { name: 'Đưa Chương 1 lên' })).toBeNull()
  expect(screen.getByRole('button', { name: 'Đưa Chương 2 lên' })).toBeTruthy()
})

test('đổi tên chương bằng ô nhập tại chỗ', async () => {
  vi.mocked(api).mockResolvedValue(undefined)
  renderEditor()

  fireEvent.click(screen.getByRole('button', { name: 'Đổi tên Chương 1' }))
  fireEvent.change(screen.getByLabelText('Tên chương'), { target: { value: 'Mở đầu' } })
  fireEvent.click(screen.getByRole('button', { name: 'Lưu tên' }))

  await waitFor(() => expect(api).toHaveBeenCalledWith('/courses/c1/sections/s1', { method: 'PUT', body: { title: 'Mở đầu' } }))
})

test('lỗi khi xóa một bài hiện ngay tại bài đó', async () => {
  vi.spyOn(window, 'confirm').mockReturnValue(true)
  vi.mocked(api).mockRejectedValue(new ApiError(422, 'course_empty', 'Khóa học chưa có bài học'))
  renderEditor()

  fireEvent.click(screen.getByRole('button', { name: 'Xóa Bài 1' }))

  const row = screen.getByText('Bài 1').closest('li') as HTMLElement
  expect(await within(row).findByRole('alert')).toBeTruthy()
})
