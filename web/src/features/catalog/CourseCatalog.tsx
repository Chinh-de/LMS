import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { api, ApiError } from '@/shared/api/http'
import type { Category, CourseSummary, Page } from '@/shared/api/types'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Card, CardContent } from '@/shared/ui/card'
import { onSubmit, Select, TextField } from '@/shared/ui/form'
import { Pager } from '@/shared/ui/layout'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'

export function CourseCatalog() {
  const [page, setPage] = useState(0)
  const [category, setCategory] = useState('')
  const categories = useQuery({ queryKey: ['categories'], queryFn: () => api<Category[]>('/categories') })
  const courses = useQuery({
    queryKey: ['catalog', category, page],
    queryFn: () => api<Page<CourseSummary>>(`/courses?page=${page}&size=9${category && `&categoryId=${category}`}`),
  })

  const mine = useQuery({
    queryKey: ['enrollments', 'ids'],
    // shortcut: chỉ đánh dấu 100 khóa đầu; khóa ngoài số đó vẫn được server báo "đã đăng ký" khi bấm
    queryFn: () => api<Page<{ courseId: string }>>('/enrollments?page=0&size=100'),
  })
  const enrolled = new Set(mine.data?.items.map((item) => item.courseId))

  return (
    <div className="space-y-4">
      <label className="surface flex w-fit flex-wrap items-center gap-2 px-3 py-2 font-bold">
        Danh mục
        <Select
          className="w-auto font-normal"
          value={category}
          onChange={(e) => {
            setCategory(e.target.value)
            setPage(0)
          }}
        >
          <option value="">Tất cả</option>
          {categories.data?.map((c) => (
            <option key={c.id} value={c.id}>{c.name}</option>
          ))}
        </Select>
      </label>
      <QueryView query={courses} isEmpty={(d) => d.total === 0} empty={<Empty title="Chưa có khóa học nào được xuất bản" />}>
        {(data) => (
          <>
            <ul className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
              {data.items.map((course) => (
                <li key={course.id}>
                  <CatalogCard course={course} enrolled={enrolled.has(course.id)} />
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

function CatalogCard({ course, enrolled }: { course: CourseSummary; enrolled: boolean }) {
  const client = useQueryClient()
  const navigate = useNavigate()
  const enroll = useMutation({
    mutationFn: (code: string | null) => api(`/courses/${course.id}/enrollments`, { method: 'POST', body: { code } }),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: ['enrollments'] })
      void navigate(`/learn/${course.id}`)
    },
  })
  const code = enroll.error instanceof ApiError ? enroll.error.code : null
  // Khóa có mã lớp: lần bấm đầu bị từ chối thì mới hỏi mã
  const needsCode = code === 'invalid_enrollment_code'

  return (
    <Card variant="clay" className="h-full overflow-hidden pt-0 pb-5">
      <div aria-hidden className="stripes h-4 border-b-[3px] border-border-strong" />
      <CardContent className="flex h-full flex-col gap-3 px-5">
        <h3 className="text-lg font-semibold break-words">{course.title}</h3>
        <div className="mt-auto space-y-2">
          {needsCode ? (
            <form className="space-y-2" onSubmit={onSubmit((data) => enroll.mutate(field(data, 'code')))}>
              <TextField label="Mã lớp" name="code" autoComplete="off" required hint={enroll.variables ? 'Mã lớp không đúng.' : 'Khóa này cần mã lớp.'} />
              <Button type="submit" disabled={enroll.isPending}>Vào lớp</Button>
            </form>
          ) : enrolled || code === 'already_enrolled' ? (
            <Button variant="outline" onClick={() => void navigate(`/learn/${course.id}`)}>Vào học</Button>
          ) : (
            <>
              <ErrorNote error={enroll.error} />
              <Button variant="secondary" onClick={() => enroll.mutate(null)} disabled={enroll.isPending}>Đăng ký học</Button>
            </>
          )}
        </div>
      </CardContent>
    </Card>
  )
}
