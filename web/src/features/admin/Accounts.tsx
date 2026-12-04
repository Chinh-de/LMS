import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Page, Profile, Role } from '@/shared/api/types'
import { ROLE_LABEL } from '@/shared/lib/access'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Select, TextField } from '@/shared/ui/form'
import { Pager, Panel } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'

type Account = Omit<Profile, 'permissions'> & { status: 'ACTIVE' | 'LOCKED' }

const roleOptions = Object.entries(ROLE_LABEL).map(([value, label]) => (
  <option key={value} value={value}>{label}</option>
))

export function Accounts({ selfId }: { selfId: string }) {
  const client = useQueryClient()
  const [filter, setFilter] = useState({ q: '', role: '', status: '', page: 0 })
  const change = (next: Partial<typeof filter>) => setFilter({ ...filter, page: 0, ...next })
  const params = new URLSearchParams({ page: String(filter.page), size: '20' })
  for (const key of ['q', 'role', 'status'] as const) if (filter[key]) params.set(key, filter[key])
  const refresh = () => client.invalidateQueries({ queryKey: ['users'] })
  const users = useQuery({ queryKey: ['users', params.toString()], queryFn: () => api<Page<Account>>(`/admin/users?${params}`), placeholderData: keepPreviousData })
  const reset = useMutation({
    mutationFn: ({ id, password }: { id: string; password: string; form: HTMLFormElement }) =>
      api(`/admin/users/${id}/password`, { method: 'PUT', body: { password } }),
    onSuccess: (_result, input) => input.form.reset(),
  })
  const update = useMutation({
    mutationFn: ({ id, ...body }: { id: string; status?: string; role?: Role }) => api(`/admin/users/${id}`, { method: 'PATCH', body }),
    onSuccess: refresh,
  })
  const create = useMutation({
    mutationFn: ({ data }: { data: FormData; form: HTMLFormElement }) =>
      api('/admin/users', {
        method: 'POST',
        body: { email: field(data, 'email'), displayName: field(data, 'displayName'), password: String(data.get('password')), role: field(data, 'role') },
      }),
    onSuccess: (_result, input) => {
      input.form.reset()
      return refresh()
    },
  })

  return (
    <div className="space-y-4">
      <Panel title="Tạo tài khoản">
        <form className="grid gap-3 sm:grid-cols-2" onSubmit={onSubmit((data, form) => create.mutate({ data, form }))}>
          <TextField label="Họ tên" name="displayName" maxLength={200} autoComplete="off" required />
          <TextField label="Email" name="email" type="email" autoComplete="off" required />
          <TextField label="Mật khẩu ban đầu" name="password" type="password" autoComplete="new-password" minLength={8} maxLength={128} required />
          <Field label="Vai trò">{(id) => <Select id={id} name="role" defaultValue="INSTRUCTOR">{roleOptions}</Select>}</Field>
          <div className="space-y-2 sm:col-span-2">
            <ErrorNote error={create.error} />
            {create.isSuccess && <p role="status">Đã tạo tài khoản.</p>}
            <Button type="submit" disabled={create.isPending}>Tạo tài khoản</Button>
          </div>
        </form>
      </Panel>
      <Panel title="Danh sách tài khoản">
        <div className="mb-3 grid gap-3 sm:grid-cols-[2fr_1fr_1fr]">
          <TextField label="Tìm theo tên hoặc email" type="search" value={filter.q} onChange={(e) => change({ q: e.target.value })} />
          <Field label="Lọc vai trò">{(id) => <Select id={id} value={filter.role} onChange={(e) => change({ role: e.target.value })}><option value="">Mọi vai trò</option>{roleOptions}</Select>}</Field>
          <Field label="Lọc trạng thái">{(id) => <Select id={id} value={filter.status} onChange={(e) => change({ status: e.target.value })}><option value="">Mọi trạng thái</option><option value="ACTIVE">Đang hoạt động</option><option value="LOCKED">Đã khóa</option></Select>}</Field>
        </div>
        <ErrorNote error={update.error ?? reset.error} />
        {reset.isSuccess && <p role="status">Đã đặt lại mật khẩu.</p>}
        <QueryView query={users}>
          {(data) => (
            <>
              <p className="text-sm text-muted-foreground">{data.total} tài khoản</p>
              <ul className="divide-y divide-border">
                {data.items.map((user) => (
                  <li key={user.id} className="flex flex-wrap items-center gap-2 py-2">
                    <span className="min-w-0 flex-1 break-words">
                      <strong>{user.displayName}</strong> ({user.email})
                      {user.status === 'LOCKED' && <strong className="text-destructive">, đã khóa</strong>}
                    </span>
                    {user.id === selfId ? (
                      <span className="text-sm text-muted-foreground">Tài khoản của bạn</span>
                    ) : (
                      <>
                        <Select
                          className="w-auto"
                          aria-label={`Vai trò của ${user.email}`}
                          value={user.role}
                          onChange={(e) => {
                            const role = e.target.value as Role
                            if (window.confirm(`Đổi vai trò của ${user.email} thành ${ROLE_LABEL[role]}?`)) update.mutate({ id: user.id, role })
                          }}
                        >
                          {roleOptions}
                        </Select>
                        <Button variant="outline" size="sm" onClick={() => update.mutate({ id: user.id, status: user.status === 'ACTIVE' ? 'LOCKED' : 'ACTIVE' })}>
                          {user.status === 'ACTIVE' ? 'Khóa' : 'Mở khóa'}
                        </Button>
                        <details className="w-full">
                          <summary className="cursor-pointer py-1 text-sm text-link">Đặt lại mật khẩu</summary>
                          <form className="flex flex-wrap items-end gap-2" onSubmit={onSubmit((data, form) => reset.mutate({ id: user.id, password: String(data.get('password')), form }))}>
                            <TextField label={`Mật khẩu mới cho ${user.email}`} name="password" type="password" autoComplete="new-password" minLength={8} maxLength={128} required />
                            <Button type="submit" variant="outline" size="sm" disabled={reset.isPending}>Đặt lại</Button>
                          </form>
                        </details>
                      </>
                    )}
                  </li>
                ))}
              </ul>
              <Pager page={data.page} size={data.size} total={data.total} onPage={(page) => setFilter({ ...filter, page })} />
            </>
          )}
        </QueryView>
      </Panel>
    </div>
  )
}
