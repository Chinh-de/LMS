import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Page } from '@/shared/api/types'
import { formatDateTime } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Pager } from '@/shared/ui/layout'
import { Empty, QueryView } from '@/shared/ui/states'

type Entry = { id: string; title: string; body: string; createdAt: string; read: boolean }
type Inbox = { unread: number; page: Page<Entry> }

const useInbox = (page: number) =>
  useQuery({
    queryKey: ['notifications', page],
    queryFn: () => api<Inbox>(`/notifications?page=${page}&size=15`),
    refetchInterval: 30_000,
  })

export function UnreadCount() {
  const unread = useInbox(0).data?.unread ?? 0
  if (!unread) return null
  return (
    <span className="ml-1 rounded-md bg-primary px-1.5 text-sm font-bold text-primary-foreground">
      {unread}
      <span className="sr-only"> chưa đọc</span>
    </span>
  )
}

export function NotificationList() {
  const [page, setPage] = useState(0)
  const inbox = useInbox(page)
  const client = useQueryClient()
  const markRead = useMutation({
    mutationFn: (id: string) => api(`/notifications/${id}/read`, { method: 'POST' }),
    onSuccess: () => client.invalidateQueries({ queryKey: ['notifications'] }),
  })

  return (
    <QueryView query={inbox} isEmpty={(d) => d.page.total === 0} empty={<Empty title="Chưa có thông báo" />}>
      {(data) => (
        <>
          <ul className="space-y-3">
            {data.page.items.map((item) => (
              <li key={item.id} className={`flex flex-wrap items-center justify-between gap-3 rounded-md border p-4 ${item.read ? 'border-border' : 'border-2 border-border-strong bg-muted'}`}>
                <div className="min-w-0">
                  <p className="font-bold break-words">{item.title}</p>
                  <p>{item.body}</p>
                  <p className="text-sm text-muted-foreground">{formatDateTime(item.createdAt)}</p>
                </div>
                {!item.read && (
                  <Button variant="outline" size="sm" onClick={() => markRead.mutate(item.id)}>Đã đọc</Button>
                )}
              </li>
            ))}
          </ul>
          <Pager page={data.page.page} size={data.page.size} total={data.page.total} onPage={setPage} />
        </>
      )}
    </QueryView>
  )
}
