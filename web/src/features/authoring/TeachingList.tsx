import { useMutation, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { api } from '@/shared/api/http'
import type { CourseSummary, Created, Page } from '@/shared/api/types'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { Pager, Panel } from '@/shared/ui/layout'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'

export function TeachingList() {
  const navigate = useNavigate()
  const [page, setPage] = useState(0)
  const mine = useQuery({ queryKey: ['teaching', page], queryFn: () => api<Page<CourseSummary>>(`/courses/mine?page=${page}&size=20`) })
  const create = useMutation({
    mutationFn: (title: string) => api<Created>('/courses', { method: 'POST', body: { title } }),
    onSuccess: ({ id }) => void navigate(`/teach/${id}`),
  })

  return (
    <div className="space-y-5">
      <Panel title="Tạo khóa mới">
        <form className="flex flex-wrap items-end gap-3" onSubmit={onSubmit((data) => create.mutate(field(data, 'title')))}>
          <div className="min-w-60 flex-1">
            <TextField label="Tên khóa học" name="title" maxLength={200} required />
          </div>
          <Button type="submit" disabled={create.isPending}>Tạo khóa</Button>
        </form>
        <ErrorNote error={create.error} />
      </Panel>
      <QueryView query={mine} isEmpty={(d) => d.total === 0} empty={<Empty title="Bạn chưa quản lý khóa nào" />}>
        {(data) => (
          <>
            <ul className="divide-y divide-border rounded-md border border-border">
              {data.items.map((course) => (
                <li key={course.id}>
                  <Link to={`/teach/${course.id}`} className="flex min-h-11 flex-wrap items-center justify-between gap-2 px-4 py-3 hover:bg-accent">
                    <span className="font-bold break-words">{course.title}</span>
                    <span className="text-sm text-muted-foreground">{course.status === 'PUBLISHED' ? 'Đã xuất bản' : 'Bản nháp'}</span>
                  </Link>
                </li>
              ))}
            </ul>
            <Pager page={data.page} size={data.size} total={data.total} onPage={setPage} />
          </>
        )}
      </QueryView>
    </div>
  )
}
