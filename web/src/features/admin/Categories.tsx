import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import type { Category } from '@/shared/api/types'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote } from '@/shared/ui/states'

export function Categories() {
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
