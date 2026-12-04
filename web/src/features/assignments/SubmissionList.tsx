import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Assignment, Page } from '@/shared/api/types'
import { Pager } from '@/shared/ui/layout'
import { Empty, QueryView } from '@/shared/ui/states'
import { SubmissionCard, type Submission } from './SubmissionCard'

export function SubmissionList({ assignment, canExtend }: { assignment: Assignment; canExtend: boolean }) {
  const client = useQueryClient()
  const [page, setPage] = useState(0)
  const key = ['submissions', assignment.id]
  const list = useQuery({
    queryKey: [...key, page],
    queryFn: () => api<Page<Submission>>(`/assignments/${assignment.id}/submissions?page=${page}&size=10`),
  })
  return (
    <div className="mt-4 space-y-3">
      <QueryView query={list} isEmpty={(d) => d.total === 0} empty={<Empty title="Chưa có bài nộp" />}>
        {(data) => (
          <>
            <ul className="space-y-3">
              {data.items.map((item) => (
                <SubmissionCard key={item.id} item={item} assignmentId={assignment.id} maxScore={assignment.maxScore} canExtend={canExtend} onChanged={() => client.invalidateQueries({ queryKey: key })} />
              ))}
            </ul>
            <Pager page={data.page} size={data.size} total={data.total} onPage={setPage} />
          </>
        )}
      </QueryView>
    </div>
  )
}
