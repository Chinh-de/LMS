import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router'
import { api, ApiError } from '@/shared/api/http'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { ErrorNote } from '@/shared/ui/states'

export function EnrollButton({ courseId, requiresCode }: { courseId: string; requiresCode: boolean }) {
  const client = useQueryClient()
  const navigate = useNavigate()
  const enroll = useMutation({
    mutationFn: (code: string | null) => api(`/courses/${courseId}/enrollments`, { method: 'POST', body: { code } }),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: ['enrollments'] })
      void navigate(`/learn/${courseId}`)
    },
  })
  const alreadyIn = enroll.error instanceof ApiError && enroll.error.code === 'already_enrolled'
  if (alreadyIn) return <Button onClick={() => void navigate(`/learn/${courseId}`)}>Vào học</Button>

  return (
    <form className="space-y-3" onSubmit={onSubmit((data) => enroll.mutate(requiresCode ? field(data, 'code') : null))}>
      {requiresCode && <TextField label="Mã lớp" name="code" autoComplete="off" required hint="Giảng viên cung cấp mã này cho lớp." />}
      <ErrorNote error={enroll.error} />
      <Button type="submit" size="lg" disabled={enroll.isPending}>Đăng ký học</Button>
    </form>
  )
}
