import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import { Button } from '@/shared/ui/button'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'

type StudentResult = {
  studentId: string
  name: string
  email: string
  attemptsUsed: number
  attemptsAllowed: number
  grade: number
  passed: boolean
}

type Props = { courseId: string; quizId: string; maxAttempts: number }

/** Kết quả theo học viên; người hết lượt mà chưa đạt được cấp thêm một lượt tại chỗ. */
export function QuizResults({ courseId, quizId, maxAttempts }: Props) {
  const client = useQueryClient()
  const [open, setOpen] = useState(false)
  const key = ['quiz-results', quizId]
  const results = useQuery({
    queryKey: key,
    queryFn: () => api<StudentResult[]>(`/courses/${courseId}/quizzes/${quizId}/results`),
    enabled: open,
  })
  const grant = useMutation({
    // Số lượt cấp thêm ghi đè lần trước, nên cộng dồn từ số đã cấp
    mutationFn: (result: StudentResult) => api(`/courses/${courseId}/quizzes/${quizId}/extra-attempts`, {
      method: 'PUT',
      body: { email: result.email, extra: result.attemptsAllowed - maxAttempts + 1 },
    }),
    onSuccess: () => client.invalidateQueries({ queryKey: key }),
  })

  return (
    <details className="mt-2" onToggle={(e) => setOpen(e.currentTarget.open)}>
      <summary className="cursor-pointer py-1 text-sm text-link">Kết quả của học viên</summary>
      <ErrorNote error={grant.error} />
      {open && (
        <QueryView query={results} isEmpty={(d) => d.length === 0} empty={<Empty title="Chưa có ai làm bài này" />}>
          {(items) => (
            <ul className="mt-2 divide-y divide-border">
              {items.map((r) => (
                <li key={r.studentId} className="flex flex-wrap items-center gap-2 py-2">
                  <span className="min-w-0 flex-1 break-words">
                    <strong>{r.name}</strong> ({r.email}): {r.grade}%, {r.passed ? 'đạt' : 'chưa đạt'}, {r.attemptsUsed}/{r.attemptsAllowed} lượt
                  </span>
                  {!r.passed && r.attemptsUsed >= r.attemptsAllowed && (
                    <Button variant="outline" size="sm" disabled={grant.isPending} onClick={() => grant.mutate(r)}>Cấp thêm 1 lượt</Button>
                  )}
                </li>
              ))}
            </ul>
          )}
        </QueryView>
      )}
    </details>
  )
}
