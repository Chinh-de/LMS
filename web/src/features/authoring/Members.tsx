import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Select, TextField } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'

type Member = { userId: string; email: string; displayName: string; role: 'INSTRUCTOR' | 'ASSISTANT' }
const ROLE = { INSTRUCTOR: 'Giảng viên', ASSISTANT: 'Trợ giảng' }

export function Members({ courseId }: { courseId: string }) {
  const client = useQueryClient()
  const key = ['members', courseId]
  const members = useQuery({ queryKey: key, queryFn: () => api<Member[]>(`/courses/${courseId}/members`) })
  const change = useMutation({
    mutationFn: (request: { path: string; method: 'PUT' | 'DELETE'; body?: unknown }) =>
      api(`/courses/${courseId}/members${request.path}`, { method: request.method, body: request.body }),
    onSuccess: () => client.invalidateQueries({ queryKey: key }),
  })

  return (
    <Panel title="Người giảng dạy">
      <QueryView query={members}>
        {(items) => (
          <ul className="mb-4 divide-y divide-border">
            {items.map((member) => (
              <li key={member.userId} className="flex flex-wrap items-center gap-2 py-2">
                <span className="min-w-0 flex-1 break-words">
                  {member.displayName} ({member.email}), {ROLE[member.role]}
                </span>
                <Button variant="ghost" size="sm" onClick={() => change.mutate({ path: `/${member.userId}`, method: 'DELETE' })}>Gỡ</Button>
              </li>
            ))}
          </ul>
        )}
      </QueryView>
      <form
        className="flex flex-wrap items-end gap-3"
        onSubmit={onSubmit((data, form) => change.mutate({ path: '', method: 'PUT', body: { email: field(data, 'email'), role: field(data, 'role') } }, { onSuccess: () => form.reset() }))}
      >
        <div className="min-w-60 flex-1"><TextField label="Email" name="email" type="email" required /></div>
        <Field label="Vai trò">
          {(id) => (
            <Select id={id} name="role" defaultValue="ASSISTANT">
              <option value="ASSISTANT">Trợ giảng</option>
              <option value="INSTRUCTOR">Giảng viên (cần tài khoản giảng viên)</option>
            </Select>
          )}
        </Field>
        <Button type="submit" variant="outline">Thêm</Button>
      </form>
      <ErrorNote error={change.error} />
    </Panel>
  )
}
