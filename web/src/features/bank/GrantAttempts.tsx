import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { ErrorNote } from '@/shared/ui/states'

/** Cấp thêm lượt làm cho một học viên đã dùng hết lượt chung. */
export function GrantAttempts({ courseId, quizId }: { courseId: string; quizId: string }) {
  const [granted, setGranted] = useState('')
  const grant = useMutation({
    mutationFn: (body: { email: string; extra: number }) =>
      api(`/courses/${courseId}/quizzes/${quizId}/extra-attempts`, { method: 'PUT', body }),
    onSuccess: (_result, body) => setGranted(`Đã cấp thêm ${body.extra} lượt cho ${body.email}, cộng với các lần cấp trước.`),
  })

  return (
    <details className="mt-2">
      <summary className="cursor-pointer py-1 text-sm text-link">Cấp thêm lượt cho một học viên</summary>
      <form
        className="mt-2 flex flex-wrap items-end gap-2"
        onSubmit={onSubmit((data) => {
          setGranted('')
          grant.mutate({ email: field(data, 'email'), extra: Number(field(data, 'extra')) })
        })}
      >
        <div className="min-w-56 flex-1"><TextField label="Email học viên" name="email" type="email" required /></div>
        <div className="w-28"><TextField label="Số lượt thêm" name="extra" type="number" min={1} max={20} defaultValue={1} required /></div>
        <Button type="submit" variant="outline" disabled={grant.isPending}>Cấp lượt</Button>
      </form>
      {granted && <p role="status" className="mt-2 text-sm">{granted}</p>}
      <ErrorNote error={grant.error} />
    </details>
  )
}
