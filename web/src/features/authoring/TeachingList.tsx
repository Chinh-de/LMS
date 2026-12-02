import { useMutation, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { api } from '@/shared/api/http'
import type { Created, ManagedCourse, Page } from '@/shared/api/types'
import { COURSE_ROLE_LABEL } from '@/shared/lib/access'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, Select, TextField } from '@/shared/ui/form'
import { Pager, Panel } from '@/shared/ui/layout'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'

export function TeachingList({ canCreate }: { canCreate: boolean }) {
  const navigate = useNavigate()
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const [state, setState] = useState('')
  // Tải một lần tối đa 100 khóa rồi lọc tại chỗ
  const mine = useQuery({ queryKey: ['teaching', 'list'], queryFn: () => api<Page<ManagedCourse>>('/courses/mine?page=0&size=100') })
  const create = useMutation({
    mutationFn: (title: string) => api<Created>('/courses', { method: 'POST', body: { title } }),
    onSuccess: ({ id }) => void navigate(`/teach/${id}`),
  })

  return (
    <div className="space-y-5">
      {canCreate && <Panel title="Tạo khóa mới">
        <form className="flex flex-wrap items-end gap-3" onSubmit={onSubmit((data) => create.mutate(field(data, 'title')))}>
          <div className="min-w-60 flex-1">
            <TextField label="Tên khóa học" name="title" maxLength={200} required />
          </div>
          <Button type="submit" disabled={create.isPending}>Tạo khóa</Button>
        </form>
        <ErrorNote error={create.error} />
      </Panel>}
      <QueryView query={mine} isEmpty={(d) => d.total === 0} empty={<Empty title={canCreate ? 'Bạn chưa có khóa nào' : 'Bạn chưa được phân công hỗ trợ khóa nào'} />}>
        {(data) => {
          const needle = search.trim().toLowerCase()
          const shown = data.items.filter((c) => c.title.toLowerCase().includes(needle) && (!state || c.status === state))
          return (
          <>
            <div className="surface mb-3 grid gap-3 p-4 sm:grid-cols-[2fr_1fr]">
              <TextField label="Tìm trong khóa của tôi" type="search" value={search} onChange={(e) => { setSearch(e.target.value); setPage(0) }} />
              <label className="space-y-1.5">
                <span className="block text-sm">Trạng thái</span>
                <Select value={state} onChange={(e) => { setState(e.target.value); setPage(0) }}>
                  <option value="">Tất cả</option>
                  <option value="PUBLISHED">Đã xuất bản</option>
                  <option value="DRAFT">Bản nháp</option>
                </Select>
              </label>
            </div>
            {shown.length === 0 && <Empty title="Không có khóa nào khớp bộ lọc" />}
            <ul className="surface divide-y divide-border overflow-hidden">
              {shown.slice(page * 20, (page + 1) * 20).map((course) => (
                <li key={course.id}>
                  <Link to={`/teach/${course.id}`} className="flex min-h-11 flex-wrap items-center justify-between gap-2 px-4 py-3 hover:bg-accent">
                    <span className="font-bold break-words">{course.title}</span>
                    <span className="text-sm text-muted-foreground">{COURSE_ROLE_LABEL[course.myRole]}, {course.status === 'PUBLISHED' ? 'đã xuất bản' : 'bản nháp'}</span>
                  </Link>
                </li>
              ))}
            </ul>
            <Pager page={page} size={20} total={shown.length} onPage={setPage} />
          </>
          )
        }}
      </QueryView>
    </div>
  )
}
