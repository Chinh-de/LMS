import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Category, Page, Profile } from '@/shared/api/types'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { Pager, Panel } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'

type Account = Profile & { status: 'ACTIVE' | 'LOCKED' }

export function AdminPanel({ selfId }: { selfId: string }) {
  return (
    <div className="space-y-4">
      <Accounts selfId={selfId} />
      <Categories />
    </div>
  )
}

function Accounts({ selfId }: { selfId: string }) {
  const client = useQueryClient()
  const [page, setPage] = useState(0)
  const users = useQuery({ queryKey: ['users', page], queryFn: () => api<Page<Account>>(`/admin/users?page=${page}&size=20`) })
  const update = useMutation({
    mutationFn: ({ id, ...body }: { id: string; status?: string; role?: string }) => api(`/admin/users/${id}`, { method: 'PATCH', body }),
    onSuccess: () => client.invalidateQueries({ queryKey: ['users'] }),
  })

  return (
    <Panel title="Người dùng">
      <ErrorNote error={update.error} />
      <QueryView query={users}>
        {(data) => (
          <>
            <ul className="divide-y divide-border">
              {data.items.map((user) => (
                <li key={user.id} className="flex flex-wrap items-center gap-2 py-2">
                  <span className="min-w-0 flex-1 break-words">
                    {user.displayName} ({user.email}){user.role === 'ADMIN' && ', quản trị'}{user.status === 'LOCKED' && <strong className="text-destructive">, đã khóa</strong>}
                  </span>
                  {user.id !== selfId && (
                    <>
                      <Button variant="outline" size="sm" onClick={() => update.mutate({ id: user.id, status: user.status === 'ACTIVE' ? 'LOCKED' : 'ACTIVE' })}>
                        {user.status === 'ACTIVE' ? 'Khóa' : 'Mở khóa'}
                      </Button>
                      <Button variant="ghost" size="sm" onClick={() => update.mutate({ id: user.id, role: user.role === 'ADMIN' ? 'USER' : 'ADMIN' })}>
                        {user.role === 'ADMIN' ? 'Bỏ quyền quản trị' : 'Cấp quyền quản trị'}
                      </Button>
                    </>
                  )}
                </li>
              ))}
            </ul>
            <Pager page={data.page} size={data.size} total={data.total} onPage={setPage} />
          </>
        )}
      </QueryView>
    </Panel>
  )
}

function Categories() {
  const client = useQueryClient()
  const categories = useQuery({ queryKey: ['categories'], queryFn: () => api<Category[]>('/categories') })
  const change = useMutation({
    mutationFn: (request: { path: string; method: 'POST' | 'DELETE'; body?: unknown }) =>
      api(`/admin/categories${request.path}`, { method: request.method, body: request.body }),
    onSuccess: () => client.invalidateQueries({ queryKey: ['categories'] }),
  })

  return (
    <Panel title="Danh mục khóa học">
      <ErrorNote error={change.error} />
      <ul className="mb-3 divide-y divide-border">
        {categories.data?.map((category) => (
          <li key={category.id} className="flex items-center gap-2 py-2">
            <span className="flex-1">{category.name}</span>
            <Button variant="ghost" size="sm" onClick={() => change.mutate({ path: `/${category.id}`, method: 'DELETE' })}>Xóa</Button>
          </li>
        ))}
      </ul>
      <form className="flex flex-wrap items-end gap-3" onSubmit={onSubmit((data, form) => change.mutate({ path: '', method: 'POST', body: { name: field(data, 'name') } }, { onSuccess: () => form.reset() }))}>
        <div className="min-w-60 flex-1"><TextField label="Tên danh mục mới" name="name" maxLength={100} required /></div>
        <Button type="submit" variant="outline">Thêm</Button>
      </form>
    </Panel>
  )
}
