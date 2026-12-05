import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Assignment } from '@/shared/api/types'
import { formatDateTime } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Panel } from '@/shared/ui/layout'
import { Markdown } from '@/shared/ui/markdown'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'
import { AssignmentForm, type AssignmentDraft } from './AssignmentForm'
import { AssignmentStudents } from './AssignmentStudents'
import { SubmissionList } from './SubmissionList'

/** Giảng viên giao và sửa bài; giảng viên và trợ giảng chấm. */
export function GradingBoard({ courseId, canAssign }: { courseId: string; canAssign: boolean }) {
  const client = useQueryClient()
  const [open, setOpen] = useState<string | null>(null)
  const [editing, setEditing] = useState<string | null>(null)
  // Đổi key để form giao bài trở về trống sau khi giao xong
  const [createKey, setCreateKey] = useState(0)
  const key = ['assignments', courseId]
  const list = useQuery({ queryKey: key, queryFn: () => api<Assignment[]>(`/courses/${courseId}/assignments`) })
  const save = useMutation({
    mutationFn: ({ id, draft }: { id?: string; draft: AssignmentDraft }) =>
      api(id ? `/assignments/${id}` : `/courses/${courseId}/assignments`, { method: id ? 'PUT' : 'POST', body: draft }),
    onSuccess: (_result, input) => {
      if (!input.id) setCreateKey((k) => k + 1)
      setEditing(null)
      return client.invalidateQueries({ queryKey: key })
    },
  })
  const creating = save.variables && !save.variables.id
  const remove = useMutation({
    mutationFn: (id: string) => api(`/assignments/${id}`, { method: 'DELETE' }),
    onSuccess: () => client.invalidateQueries({ queryKey: key }),
  })

  return (
    <div className="space-y-4">
      {canAssign && (
        <Panel title="Giao bài tập mới">
          <AssignmentForm key={createKey} submitLabel="Giao bài" pending={save.isPending} error={creating ? save.error : null}
            onSave={(draft) => save.mutate({ draft })} />
        </Panel>
      )}
      <ErrorNote error={remove.error} />
      <QueryView query={list} isEmpty={(d) => d.length === 0} empty={<Empty title="Chưa giao bài tập nào" />}>
        {(items) =>
          items.map((assignment) => (
            <Panel
              key={assignment.id}
              title={assignment.title}
              actions={
                <div className="flex flex-wrap gap-2">
                  {canAssign && editing !== assignment.id && (
                    <>
                      <Button variant="ghost" size="sm" onClick={() => { save.reset(); setEditing(assignment.id) }}>Sửa</Button>
                      <Button variant="ghost" size="sm" disabled={remove.isPending}
                        onClick={() => window.confirm(`Xóa bài tập "${assignment.title}"?`) && remove.mutate(assignment.id)}>Xóa</Button>
                    </>
                  )}
                  <Button variant="outline" size="sm" aria-expanded={open === assignment.id} onClick={() => setOpen(open === assignment.id ? null : assignment.id)}>
                    {open === assignment.id ? 'Thu gọn' : 'Xem bài nộp'}
                  </Button>
                </div>
              }
            >
              {editing === assignment.id ? (
                <AssignmentForm initial={assignment} submitLabel="Lưu thay đổi" pending={save.isPending} error={save.error}
                  onSave={(draft) => save.mutate({ id: assignment.id, draft })} onCancel={() => setEditing(null)} />
              ) : (
                <>
                  <p className="text-sm text-muted-foreground">Hạn {formatDateTime(assignment.dueAt)}, thang {assignment.maxScore}</p>
                  {assignment.instructions && <Markdown className="mt-2">{assignment.instructions}</Markdown>}
                </>
              )}
              {open === assignment.id && (
                <>
                  <AssignmentStudents assignment={assignment} canExtend={canAssign} />
                  <SubmissionList assignment={assignment} canExtend={canAssign} />
                </>
              )}
            </Panel>
          ))
        }
      </QueryView>
    </div>
  )
}
