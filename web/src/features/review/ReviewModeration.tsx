import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Page } from '@/shared/api/types'
import { formatDateTime } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Pager } from '@/shared/ui/layout'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'
import type { ModerationReviewItem } from './types'

/** Bảng kiểm duyệt đánh giá cho quản trị viên. */
export function ReviewModeration() {
  const client = useQueryClient()
  const [page, setPage] = useState(0)

  const query = useQuery({
    queryKey: ['admin-reviews', page],
    queryFn: () => api<Page<ModerationReviewItem>>(`/reviews?page=${page}&size=20`),
  })

  const toggleMutation = useMutation({
    mutationFn: ({ id, hidden }: { id: string; hidden: boolean }) =>
      api<ModerationReviewItem>(`/reviews/${id}/hidden`, { method: 'PUT', body: { hidden } }),
    onSuccess: () => {
      void client.invalidateQueries({ queryKey: ['admin-reviews'] })
    },
  })

  return (
    <div className="space-y-4">
      <ErrorNote error={toggleMutation.error} />
      <QueryView
        query={query}
        isEmpty={(data) => data.total === 0}
        empty={<Empty title="Chưa có đánh giá nào" />}
      >
        {(data) => (
          <>
            <ul className="space-y-3">
              {data.items.map((item) => (
                <li key={item.id} className="surface flex flex-wrap items-start justify-between gap-4 p-4">
                  <div className="min-w-0 flex-1 space-y-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-bold">{item.courseTitle}</span>
                      <span className="rounded-md border-2 border-border-strong bg-secondary px-2 text-sm font-bold">
                        {item.rating} sao
                      </span>
                      {item.hidden && (
                        <span className="rounded-md border-2 border-border-strong bg-tint-peach px-2 text-sm font-bold">
                          Đang ẩn
                        </span>
                      )}
                    </div>
                    <p className="text-sm text-muted-foreground">
                      {item.authorName} · {formatDateTime(item.updatedAt)}
                    </p>
                    {item.comment && <p className="whitespace-pre-line">{item.comment}</p>}
                  </div>
                  <Button
                    variant={item.hidden ? 'outline' : 'default'}
                    size="sm"
                    disabled={toggleMutation.isPending}
                    onClick={() => toggleMutation.mutate({ id: item.id, hidden: !item.hidden })}
                  >
                    {item.hidden ? 'Hiện lại' : 'Ẩn đánh giá'}
                  </Button>
                </li>
              ))}
            </ul>
            <Pager page={data.page} size={data.size} total={data.total} onPage={setPage} />
          </>
        )}
      </QueryView>
    </div>
  )
}
