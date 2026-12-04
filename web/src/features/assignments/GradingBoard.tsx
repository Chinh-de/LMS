import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Assignment, Created } from '@/shared/api/types'
import { field, formatDateTime, fromLocalInput } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField, Textarea, Field } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { Markdown } from '@/shared/ui/markdown'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'
import { SubmissionList } from './SubmissionList'

/** Giảng viên giao bài; giảng viên và trợ giảng chấm. */
export function GradingBoard({ courseId, canAssign }: { courseId: string; canAssign: boolean }) {
  const client = useQueryClient()
  const [open, setOpen] = useState<string | null>(null)
  const list = useQuery({ queryKey: ['assignments', courseId], queryFn: () => api<Assignment[]>(`/courses/${courseId}/assignments`) })
  const create = useMutation({
    mutationFn: ({ data }: { data: FormData; form: HTMLFormElement }) =>
      api<Created>(`/courses/${courseId}/assignments`, {
        method: 'POST',
        body: {
          title: field(data, 'title'),
          instructions: field(data, 'instructions'),
          maxScore: Number(field(data, 'maxScore')),
          dueAt: fromLocalInput(field(data, 'dueAt')),
        },
      }),
    onSuccess: (_result, input) => {
      input.form.reset()
      return client.invalidateQueries({ queryKey: ['assignments', courseId] })
    },
  })

  return (
    <div className="space-y-4">
      {canAssign && <Panel title="Giao bài tập mới">
        <form className="grid gap-3 sm:grid-cols-2" onSubmit={onSubmit((data, form) => create.mutate({ data, form }))}>
          <TextField label="Tên bài tập" name="title" required />
          <TextField label="Hạn nộp" name="dueAt" type="datetime-local" required />
          <TextField label="Thang điểm" name="maxScore" type="number" min={1} max={1000} defaultValue={10} required />
          <div className="sm:col-span-2">
            <Field label="Yêu cầu" hint="Viết được Markdown">{(id) => <Textarea id={id} name="instructions" />}</Field>
          </div>
          <div className="space-y-2 sm:col-span-2">
            <ErrorNote error={create.error} />
            <Button type="submit" disabled={create.isPending}>Giao bài</Button>
          </div>
        </form>
      </Panel>}
      <QueryView query={list} isEmpty={(d) => d.length === 0} empty={<Empty title="Chưa giao bài tập nào" />}>
        {(items) =>
          items.map((assignment) => (
            <Panel
              key={assignment.id}
              title={assignment.title}
              actions={
                <Button variant="outline" size="sm" aria-expanded={open === assignment.id} onClick={() => setOpen(open === assignment.id ? null : assignment.id)}>
                  {open === assignment.id ? 'Thu gọn' : 'Xem bài nộp'}
                </Button>
              }
            >
              <p className="text-sm text-muted-foreground">Hạn {formatDateTime(assignment.dueAt)}, thang {assignment.maxScore}</p>
              {assignment.instructions && <Markdown className="mt-2">{assignment.instructions}</Markdown>}
              {open === assignment.id && <SubmissionList assignment={assignment} canExtend={canAssign} />}
            </Panel>
          ))
        }
      </QueryView>
    </div>
  )
}
