import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Page } from '@/shared/api/types'
import { formatDateTime } from '@/shared/lib/format'
import { Pager } from '@/shared/ui/layout'
import { Empty, QueryView } from '@/shared/ui/states'

type Entry = { occurredAt: string; actorName: string; detail: string }

export function AuditTrail() {
  const [page, setPage] = useState(0)
  const log = useQuery({ queryKey: ['audit-log', page], queryFn: () => api<Page<Entry>>(`/admin/audit-log?page=${page}&size=20`) })

  return (
    <QueryView query={log} isEmpty={(d) => d.total === 0} empty={<Empty title="Chưa có thao tác quản trị nào" />}>
      {(data) => (
        <>
          <ol className="surface divide-y divide-border">
            {data.items.map((entry, index) => (
              <li key={`${entry.occurredAt}-${index}`} className="px-4 py-3">
                <p className="font-bold break-words">{entry.detail}</p>
                <p className="text-sm text-muted-foreground">{entry.actorName}, {formatDateTime(entry.occurredAt)}</p>
              </li>
            ))}
          </ol>
          <Pager page={data.page} size={data.size} total={data.total} onPage={setPage} />
        </>
      )}
    </QueryView>
  )
}
