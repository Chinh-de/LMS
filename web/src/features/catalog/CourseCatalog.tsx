import type { ReactNode } from 'react'
import { Link, useSearchParams } from 'react-router'
import { Button } from '@/shared/ui/button'
import { onSubmit, Select, TextField } from '@/shared/ui/form'
import { Pager } from '@/shared/ui/layout'
import { Empty, QueryView } from '@/shared/ui/states'
import { field } from '@/shared/lib/format'
import { CourseCard } from './CourseCard'
import { useCategories, usePublicCourses, useSubjects } from './publicCourses'
import { useEnrolledIds } from './useEnrolledIds'

/** Tìm kiếm nằm trên địa chỉ trang để chia sẻ được và nút quay lại hoạt động đúng. */
export function CourseCatalog({ isStudent, renderRating }: { isStudent: boolean; renderRating?: (courseId: string) => ReactNode }) {
  const [params, setParams] = useSearchParams()
  const text = params.get('q') ?? ''
  const categoryId = params.get('category') ?? ''
  const page = Number(params.get('page') ?? 0) || 0
  const subject = params.get('subject') ?? ''
  const categories = useCategories()
  const subjects = useSubjects()
  const courses = usePublicCourses(page, 9, text, categoryId, subject)
  const enrolled = useEnrolledIds(isStudent)

  const show = (next: { q?: string; category?: string; subject?: string; page?: number }) => {
    const merged = { q: text, category: categoryId, subject, page: 0, ...next }
    setParams(Object.fromEntries(Object.entries(merged).filter(([, value]) => value).map(([key, value]) => [key, String(value)])))
  }

  return (
    <div className="space-y-5">
      <form role="search" className="surface flex flex-wrap items-end gap-3 p-4" onSubmit={onSubmit((data) => show({ q: field(data, 'q') }))}>
        <div className="min-w-56 flex-1">
          <TextField key={text} label="Tìm khóa học" name="q" type="search" maxLength={100} defaultValue={text} />
        </div>
        <label className="space-y-1.5">
          <span className="block text-sm">Lớp</span>
          <Select className="w-auto" value={categoryId} onChange={(e) => show({ category: e.target.value })}>
            <option value="">Tất cả</option>
            {categories.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </Select>
        </label>
        <label className="space-y-1.5">
          <span className="block text-sm">Môn học</span>
          <Select className="w-auto" value={subject} onChange={(e) => show({ subject: e.target.value })}>
            <option value="">Tất cả</option>
            {subjects.data?.map((name) => <option key={name} value={name}>{name}</option>)}
          </Select>
        </label>
        <Button type="submit">Tìm</Button>
        {(text || categoryId || subject) && <Button type="button" variant="ghost" onClick={() => setParams({})}>Xóa lọc</Button>}
      </form>
      <QueryView
        query={courses}
        isEmpty={(d) => d.total === 0}
        empty={<Empty title={text || categoryId || subject ? 'Không tìm thấy khóa phù hợp' : 'Chưa có khóa học nào được xuất bản'} />}
      >
        {(data) => (
          <>
            <ul className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
              {data.items.map((course) => (
                <li key={course.id}>
                  <CourseCard
                    course={course}
                    rating={renderRating?.(course.id)}
                    action={
                      enrolled.has(course.id) ? (
                        <Button asChild><Link to={`/learn/${course.id}`}>Vào học</Link></Button>
                      ) : (
                        <Button asChild variant="outline"><Link to={`/courses/${course.id}`}>Xem khóa học</Link></Button>
                      )
                    }
                  />
                </li>
              ))}
            </ul>
            <Pager page={data.page} size={data.size} total={data.total} onPage={(next) => show({ page: next })} />
          </>
        )}
      </QueryView>
    </div>
  )
}
