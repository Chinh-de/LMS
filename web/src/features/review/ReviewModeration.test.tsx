import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { session } from '@/shared/lib/session'
import { CourseRating } from './CourseRating'
import { CourseReviews } from './CourseReviews'
import { ReviewModeration } from './ReviewModeration'

const reply = (status: number, body: unknown) => Promise.resolve(new Response(JSON.stringify(body), { status }))

function wrap(ui: React.ReactNode) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(<QueryClientProvider client={client}>{ui}</QueryClientProvider>)
}

beforeEach(() => sessionStorage.clear())
afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

test('thẻ khóa học hiển thị điểm sao trung bình và số lượt đánh giá', async () => {
  vi.stubGlobal('fetch', () =>
    reply(200, { average: 4.5, count: 12, reviews: { items: [], page: 0, size: 1, total: 12 } }),
  )

  wrap(<CourseRating courseId="c1" />)
  await screen.findByText('4.5')
  expect(screen.getByText('(12)')).toBeTruthy()
})

test('khách xem được danh sách đánh giá công khai', async () => {
  vi.stubGlobal('fetch', () =>
    reply(200, {
      average: 4.5,
      count: 1,
      reviews: {
        items: [
          {
            id: 'r1',
            courseId: 'c1',
            authorName: 'An',
            rating: 5,
            comment: 'Rất dễ hiểu',
            updatedAt: '2026-12-05T10:00:00Z',
          },
        ],
        page: 0,
        size: 10,
        total: 1,
      },
    }),
  )

  wrap(<CourseReviews courseId="c1" />)
  await screen.findByText('Rất dễ hiểu')
  expect(screen.getByText('An')).toBeTruthy()
})

test('học viên đang học giữ nguyên số sao cũ khi sửa nhận xét', async () => {
  session.start('token')
  let sentBody: unknown = null
  vi.stubGlobal('fetch', (url: string, init?: RequestInit) => {
    if (url.includes('/enrollments')) {
      return reply(200, { items: [{ courseId: 'c1' }], page: 0, size: 100, total: 1 })
    }
    if (url.endsWith('/reviews/mine') && init?.method === 'PUT') {
      sentBody = JSON.parse(String(init.body))
      return reply(200, { id: 'r1', courseId: 'c1', authorName: 'An', rating: 3, comment: 'Đã sửa', updatedAt: '2026-12-05T11:00:00Z' })
    }
    if (url.endsWith('/reviews/mine')) {
      return reply(200, { id: 'r1', courseId: 'c1', authorName: 'An', rating: 3, comment: 'Cũ', updatedAt: '2026-12-05T10:00:00Z' })
    }
    return reply(200, { average: 3.0, count: 1, reviews: { items: [], page: 0, size: 10, total: 0 } })
  })

  wrap(<CourseReviews courseId="c1" />)
  const threeStar = await screen.findByRole('button', { name: '3 sao' })
  expect(threeStar.getAttribute('aria-pressed')).toBe('true')

  fireEvent.change(screen.getByLabelText(/Nhận xét/), { target: { value: 'Đã sửa' } })
  fireEvent.click(screen.getByRole('button', { name: 'Cập nhật' }))

  await waitFor(() => expect(sentBody).toEqual({ rating: 3, comment: 'Đã sửa' }))
})

test('quản trị viên ẩn và hiện lại đánh giá vi phạm', async () => {
  let hidden = false
  vi.stubGlobal('fetch', (_url: string, init?: RequestInit) => {
    if (init?.method === 'PUT') {
      hidden = (JSON.parse(String(init.body)) as { hidden: boolean }).hidden
      return reply(200, {
        id: 'r1',
        courseId: 'c1',
        courseTitle: 'Java',
        authorName: 'An',
        rating: 1,
        comment: 'Spam',
        hidden,
        updatedAt: '2026-12-05T10:00:00Z',
      })
    }
    return reply(200, {
      items: [
        {
          id: 'r1',
          courseId: 'c1',
          courseTitle: 'Java',
          authorName: 'An',
          rating: 1,
          comment: 'Spam',
          hidden,
          updatedAt: '2026-12-05T10:00:00Z',
        },
      ],
      page: 0,
      size: 20,
      total: 1,
    })
  })

  wrap(<ReviewModeration />)
  fireEvent.click(await screen.findByRole('button', { name: 'Ẩn đánh giá' }))
  await waitFor(() => expect(screen.getByText('Đang ẩn')).toBeTruthy())

  fireEvent.click(screen.getByRole('button', { name: 'Hiện lại' }))
  await waitFor(() => expect(screen.queryByText('Đang ẩn')).toBeNull())
})
