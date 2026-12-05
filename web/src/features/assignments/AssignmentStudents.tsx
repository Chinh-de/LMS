import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Assignment } from '@/shared/api/types'
import { field, formatDateTime, fromLocalInput } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'

type StudentStatus = {
  studentId: string
  name: string
  email: string
  dueAt: string
  submittedAt: string | null
  score: number | null
}

/** Mọi học viên của khóa với tình trạng nộp; giảng viên gia hạn được cả cho người chưa nộp. */
export function AssignmentStudents({ assignment, canExtend }: { assignment: Assignment; canExtend: boolean }) {
  const client = useQueryClient()
  const [onlyMissing, setOnlyMissing] = useState(false)
  const key = ['assignment-students', assignment.id]
  const list = useQuery({ queryKey: key, queryFn: () => api<StudentStatus[]>(`/assignments/${assignment.id}/students`) })
  const extend = useMutation({
    mutationFn: ({ studentId, dueAt }: { studentId: string; dueAt: string | null }) =>
      api(`/assignments/${assignment.id}/extensions/${studentId}`, { method: 'PUT', body: { dueAt } }),
    onSuccess: () => client.invalidateQueries({ queryKey: key }),
  })

  return (
    <div className="mt-4 space-y-3">
      <label className="flex min-h-11 items-center gap-2">
        <input type="checkbox" className="size-5" checked={onlyMissing} onChange={(e) => setOnlyMissing(e.target.checked)} />
        Chỉ người chưa nộp
      </label>
      <ErrorNote error={extend.error} />
      <QueryView query={list} isEmpty={(d) => d.length === 0} empty={<Empty title="Khóa chưa có học viên" />}>
        {(students) => (
          <ul className="divide-y divide-border">
            {students.filter((s) => !onlyMissing || !s.submittedAt).map((student) => (
              <li key={student.studentId} className="space-y-1 py-2">
                <p className="break-words">
                  <strong>{student.name}</strong> ({student.email}):{' '}
                  {student.submittedAt ? `nộp ${formatDateTime(student.submittedAt)}` : 'chưa nộp'}
                  {student.score !== null && `, ${student.score}/${assignment.maxScore} điểm`}
                </p>
                <p className="text-sm text-muted-foreground">Hạn: {formatDateTime(student.dueAt)}</p>
                {canExtend && !student.submittedAt && (
                  <form className="flex flex-wrap items-end gap-2"
                    onSubmit={onSubmit((data) => extend.mutate({ studentId: student.studentId, dueAt: fromLocalInput(field(data, 'dueAt')) }))}>
                    <TextField label={`Hạn mới cho ${student.name}`} name="dueAt" type="datetime-local" required />
                    <Button type="submit" variant="outline" size="sm" disabled={extend.isPending}>Gia hạn</Button>
                  </form>
                )}
              </li>
            ))}
          </ul>
        )}
      </QueryView>
    </div>
  )
}
