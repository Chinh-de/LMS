import type { Assignment } from '@/shared/api/types'
import { field, fromLocalInput, toLocalInput } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Textarea, TextField } from '@/shared/ui/form'
import { ErrorNote } from '@/shared/ui/states'

export type AssignmentDraft = { title: string; instructions: string; maxScore: number; dueAt: string | null }

type Props = {
  initial?: Assignment
  submitLabel: string
  pending: boolean
  error: unknown
  onSave: (draft: AssignmentDraft) => void
  onCancel?: () => void
}

/** Form giao và sửa bài tập. */
export function AssignmentForm({ initial, submitLabel, pending, error, onSave, onCancel }: Props) {
  return (
    <form
      className="grid gap-3 sm:grid-cols-2"
      onSubmit={onSubmit((data) => onSave({
        title: field(data, 'title'),
        instructions: field(data, 'instructions'),
        maxScore: Number(field(data, 'maxScore')),
        dueAt: fromLocalInput(field(data, 'dueAt')),
      }))}
    >
      <TextField label="Tên bài tập" name="title" defaultValue={initial?.title} required />
      <TextField label="Hạn nộp" name="dueAt" type="datetime-local" defaultValue={toLocalInput(initial?.dueAt ?? null)} required />
      <TextField label="Thang điểm" name="maxScore" type="number" min={1} max={1000} defaultValue={initial?.maxScore ?? 10} required />
      <div className="sm:col-span-2">
        <Field label="Yêu cầu" hint="Viết được Markdown">{(id) => <Textarea id={id} name="instructions" defaultValue={initial?.instructions} />}</Field>
      </div>
      <div className="space-y-2 sm:col-span-2">
        <ErrorNote error={error} />
        <div className="flex gap-2">
          <Button type="submit" disabled={pending}>{submitLabel}</Button>
          {onCancel && <Button type="button" variant="ghost" onClick={onCancel}>Hủy</Button>}
        </div>
      </div>
    </form>
  )
}
