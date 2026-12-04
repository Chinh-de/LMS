import { useMutation } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { api } from '@/shared/api/http'
import { openAsset } from '@/shared/api/media'
import type { Attachment } from '@/shared/api/types'
import { field, formatDateTime, fromLocalInput } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { Markdown } from '@/shared/ui/markdown'
import { ErrorNote } from '@/shared/ui/states'

type GradeEntry = { score: number | null; comment: string; at: string; undo: boolean }
export type Submission = {
  id: string
  studentId: string
  studentName: string
  text: string
  files: Attachment[]
  submittedAt: string
  score: number | null
  history: GradeEntry[]
}

type Props = {
  item: Submission
  assignmentId: string
  maxScore: number
  canExtend: boolean
  onChanged: () => unknown
  heading?: ReactNode
}

export function SubmissionCard({ item, assignmentId, maxScore, canExtend, onChanged, heading }: Props) {
  const action = useMutation({
    mutationFn: (request: { path: string; method: 'PUT' | 'POST'; body?: unknown }) =>
      api(request.path, { method: request.method, body: request.body }),
    onSuccess: () => onChanged(),
  })
  const download = useMutation({ mutationFn: openAsset })
  const last = item.history.at(-1)

  return (
    <li className="space-y-2 rounded-md border border-border p-3">
      {heading}
      <p>
        <strong>{item.studentName}</strong>, nộp {formatDateTime(item.submittedAt)}.{' '}
        {item.score === null ? 'Chưa chấm' : `Điểm ${item.score}/${maxScore}`}
      </p>
      {item.text && <Markdown>{item.text}</Markdown>}
      <div className="flex flex-wrap gap-2">
        {item.files.map((file) => (
          <Button key={file.assetId} variant="outline" size="sm" onClick={() => download.mutate(file.assetId)}>
            {file.name}
          </Button>
        ))}
      </div>
      <ErrorNote error={action.error ?? download.error} />
      <form
        // Đổi key để ô điểm hiện đúng giá trị sau khi chấm hoặc hoàn tác
        key={item.history.length}
        className="flex flex-wrap items-end gap-2"
        onSubmit={onSubmit((form) =>
          action.mutate({ path: `/submissions/${item.id}/grade`, method: 'PUT', body: { score: Number(field(form, 'score')), comment: field(form, 'comment') } }),
        )}
      >
        <div className="w-24">
          <TextField label="Điểm" name="score" type="number" min={0} max={maxScore} defaultValue={item.score ?? ''} required />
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
      {canExtend && (
        <details>
          <summary className="cursor-pointer py-2 text-link">Gia hạn cho học viên này</summary>
          <form
            className="flex flex-wrap items-end gap-2"
            onSubmit={onSubmit((form) =>
              action.mutate({ path: `/assignments/${assignmentId}/extensions/${item.studentId}`, method: 'PUT', body: { dueAt: fromLocalInput(field(form, 'dueAt')) } }),
            )}
          >
            <TextField label="Hạn mới" name="dueAt" type="datetime-local" required />
            <Button type="submit" variant="outline">Gia hạn</Button>
          </form>
        </details>
      )}
    </li>
  )
}
