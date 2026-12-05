import { Star } from '@phosphor-icons/react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState, useSyncExternalStore } from 'react'
import { api, ApiError } from '@/shared/api/http'
import type { Page } from '@/shared/api/types'
import { formatDateTime } from '@/shared/lib/format'
import { session } from '@/shared/lib/session'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Textarea } from '@/shared/ui/form'
import { Pager, Panel } from '@/shared/ui/layout'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'
import type { CourseReviewsPage, ReviewItem } from './types'

function Stars({ rating }: { rating: number }) {
  return (
    <span className="inline-flex items-center gap-0.5" aria-label={`${rating} trên 5 sao`}>
      {[1, 2, 3, 4, 5].map((value) => (
        <Star
          key={value}
          weight={value <= rating ? 'fill' : 'regular'}
          className={`size-4 ${value <= rating ? 'text-primary' : 'text-muted-foreground'}`}
          aria-hidden
        />
      ))}
    </span>
  )
}

function ReviewForm({ courseId, mine, onChanged }: { courseId: string; mine: ReviewItem | null | undefined; onChanged: () => void }) {
  const [rating, setRating] = useState(mine?.rating ?? 5)

  const saveMutation = useMutation({
    mutationFn: (body: { rating: number; comment: string | null }) =>
      api<ReviewItem>(`/courses/${courseId}/reviews/mine`, { method: 'PUT', body }),
    onSuccess: onChanged,
  })

  const deleteMutation = useMutation({
    mutationFn: () => api<void>(`/courses/${courseId}/reviews/mine`, { method: 'DELETE' }),
    onSuccess: onChanged,
  })

  return (
    <form
      className="mb-6 space-y-3 rounded-lg border-2 border-border-strong bg-card p-4"
      onSubmit={onSubmit((data) => {
        const raw = String(data.get('comment') ?? '').trim()
        saveMutation.mutate({ rating, comment: raw || null })
      })}
    >
      <p className="font-bold">{mine ? 'Cập nhật đánh giá của bạn' : 'Gửi đánh giá của bạn'}</p>
      <div className="flex flex-wrap items-center gap-2" role="group" aria-label="Chọn số sao">
        {[1, 2, 3, 4, 5].map((value) => (
          <Button
            key={value}
            type="button"
            size="sm"
            variant={rating === value ? 'default' : 'outline'}
            aria-pressed={rating === value}
            onClick={() => setRating(value)}
          >
            {value} sao
          </Button>
        ))}
      </div>
      <Field label="Nhận xét (tùy chọn, tối đa 2000 ký tự)">
        {(id) => <Textarea id={id} name="comment" maxLength={2000} defaultValue={mine?.comment ?? ''} />}
      </Field>
      <ErrorNote error={saveMutation.error ?? deleteMutation.error} />
      <div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={saveMutation.isPending}>
          {mine ? 'Cập nhật' : 'Gửi đánh giá'}
        </Button>
        {mine && (
          <Button
            type="button"
            variant="outline"
            disabled={deleteMutation.isPending}
            onClick={() => deleteMutation.mutate()}
          >
            Xóa đánh giá
          </Button>
        )}
      </div>
    </form>
  )
}

/** Phần đánh giá khóa học trên trang giới thiệu khóa. */
export function CourseReviews({ courseId }: { courseId: string }) {
  const client = useQueryClient()
  const token = useSyncExternalStore(session.subscribe, session.token)
  const [page, setPage] = useState(0)

  const listQuery = useQuery({
    queryKey: ['course-reviews', courseId, page],
    queryFn: () => api<CourseReviewsPage>(`/courses/${courseId}/reviews?page=${page}&size=10`),
  })

  const enrolledQuery = useQuery({
    queryKey: ['enrollments-check', Boolean(token)],
    queryFn: () => api<Page<{ courseId: string }>>('/enrollments?size=100'),
    enabled: Boolean(token),
    retry: false,
  })
  const isEnrolled = enrolledQuery.data?.items.some((item) => item.courseId === courseId) ?? false

  const mineQuery = useQuery({
    queryKey: ['my-review', courseId, Boolean(token)],
    queryFn: async () => {
      try {
        return await api<ReviewItem>(`/courses/${courseId}/reviews/mine`)
      } catch (err) {
        if (err instanceof ApiError && err.status === 404) return null
        throw err
      }
    },
    enabled: Boolean(token) && isEnrolled,
  })

  const refresh = () => {
    void client.invalidateQueries({ queryKey: ['course-reviews', courseId] })
    void client.invalidateQueries({ queryKey: ['course-rating', courseId] })
    void client.invalidateQueries({ queryKey: ['my-review', courseId] })
  }

  const mine = mineQuery.data

  return (
    <section className="mt-6">
      <Panel
        title={
          listQuery.data && listQuery.data.count > 0
            ? `Đánh giá khóa học (${listQuery.data.average.toFixed(1)} sao · ${listQuery.data.count} lượt)`
            : 'Đánh giá khóa học'
        }
      >
        {isEnrolled && !mineQuery.isLoading && (
          <ReviewForm key={mine ? `${mine.id}-${mine.updatedAt}` : 'new'} courseId={courseId} mine={mine} onChanged={refresh} />
        )}

        <QueryView
          query={listQuery}
          isEmpty={(data) => data.reviews.total === 0}
          empty={<Empty title="Chưa có đánh giá nào" />}
        >
          {(data) => (
            <>
              <ul className="divide-y divide-border">
                {data.reviews.items.map((review) => (
                  <li key={review.id} className="space-y-1.5 py-3">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="font-bold">{review.authorName}</span>
                      <span className="text-sm text-muted-foreground">{formatDateTime(review.updatedAt)}</span>
                    </div>
                    <Stars rating={review.rating} />
                    {review.comment && <p className="whitespace-pre-line">{review.comment}</p>}
                  </li>
                ))}
              </ul>
              <Pager page={data.reviews.page} size={data.reviews.size} total={data.reviews.total} onPage={setPage} />
            </>
          )}
        </QueryView>
      </Panel>
    </section>
  )
}
