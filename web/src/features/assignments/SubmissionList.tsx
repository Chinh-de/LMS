import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import { openAsset } from '@/shared/api/media'
import type { Assignment, Attachment, Page } from '@/shared/api/types'
import { field, formatDateTime, fromLocalInput } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { Pager } from '@/shared/ui/layout'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'

type GradeEntry = { score: number | null; comment: string; at: string; undo: boolean }
type Submission = {
  id: string
  studentId: string
  studentName: string
  text: string
  files: Attachment[]
  submittedAt: string
  score: number | null
  history: GradeEntry[]
}

export function SubmissionList({ assignment, canExtend }: { assignment: Assignment; canExtend: boolean }) {
  const client = useQueryClient()
  const [page, setPage] = useState(0)
  const key = ['submissions', assignment.id]
  const list = useQuery({
    queryKey: [...key, page],
    queryFn: () => api<Page<Submission>>(`/assignments/${assignment.id}/submissions?page=${page}&size=10`),
  })
  const action = useMutation({
    mutationFn: (request: { path: string; method: 'PUT' | 'POST'; body?: unknown }) =>
      api(request.path, { method: request.method, body: request.body }),
    onSuccess: () => client.invalidateQueries({ queryKey: key }),
  })
  const download = useMutation({ mutationFn: openAsset })

  return (
    <div className="mt-4 space-y-3">
      <ErrorNote error={action.error ?? download.error} />
      <QueryView query={list} isEmpty={(d) => d.total === 0} empty={<Empty title="Chưa có bài nộp" />}>
        {(data) => (
          <>
            <ul className="space-y-3">
              {data.items.map((item) => {
                const last = item.history.at(-1)
                return (
                  <li key={item.id} className="space-y-2 rounded-md border border-border p-3">
                    <p>
                      <strong>{item.studentName}</strong>, nộp {formatDateTime(item.submittedAt)}.{' '}
                      {item.score === null ? 'Chưa chấm' : `Điểm ${item.score}/${assignment.maxScore}`}
                    </p>
                    <p className="break-words whitespace-pre-wrap">{item.text}</p>
                    <div className="flex flex-wrap gap-2">
                      {item.files.map((file) => (
                        <Button key={file.assetId} variant="outline" size="sm" onClick={() => download.mutate(file.assetId)}>
                          {file.name}
                        </Button>
                      ))}
                    </div>
                    <form
                      // Đổi key để ô điểm hiện đúng giá trị sau khi chấm hoặc hoàn tác
                      key={item.history.length}
                      className="flex flex-wrap items-end gap-2"
                      onSubmit={onSubmit((form) =>
                        action.mutate({ path: `/submissions/${item.id}/grade`, method: 'PUT', body: { score: Number(field(form, 'score')), comment: field(form, 'comment') } }),
                      )}
                    >
                      <div className="w-24">
                        <TextField label="Điểm" name="score" type="number" min={0} max={assignment.maxScore} defaultValue={item.score ?? ''} required />
                      </div>
                      <div className="min-w-48 flex-1">
                        <TextField label="Nhận xét" name="comment" defaultValue={last?.score != null ? last.comment : ''} />
                      </div>
                      <Button type="submit" variant="outline" disabled={action.isPending}>Lưu điểm</Button>
                      {last && !last.undo && (
                        <Button type="button" variant="ghost" disabled={action.isPending} onClick={() => action.mutate({ path: `/submissions/${item.id}/grade/undo`, method: 'POST' })}>
                          Hoàn tác
                        </Button>
                      )}
                    </form>
                    {canExtend && <details>
                      <summary className="cursor-pointer py-2 text-link">Gia hạn cho học viên này</summary>
                      <form
                        className="flex flex-wrap items-end gap-2"
                        onSubmit={onSubmit((form) =>
                          action.mutate({ path: `/assignments/${assignment.id}/extensions/${item.studentId}`, method: 'PUT', body: { dueAt: fromLocalInput(field(form, 'dueAt')) } }),
                        )}
                      >
                        <TextField label="Hạn mới" name="dueAt" type="datetime-local" required />
                        <Button type="submit" variant="outline">Gia hạn</Button>
                      </form>
                    </details>}
                  </li>
                )
              })}
            </ul>
            <Pager page={data.page} size={data.size} total={data.total} onPage={setPage} />
          </>
        )}
      </QueryView>
    </div>
  )
}
