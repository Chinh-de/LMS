import { useMutation, useQuery } from '@tanstack/react-query'
import { useNavigate } from 'react-router'
import { api } from '@/shared/api/http'
import type { Category, CourseTree, Created } from '@/shared/api/types'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Select, TextField } from '@/shared/ui/form'
import { field } from '@/shared/lib/format'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote } from '@/shared/ui/states'
import { CourseIntroForm } from './CourseIntroForm'
import { Members } from './Members'
import { useCourseChange } from './useCourseTree'

export function CourseSettings({ course }: { course: CourseTree }) {
  const navigate = useNavigate()
  const change = useCourseChange(course.id)
  const categories = useQuery({ queryKey: ['categories'], queryFn: () => api<Category[]>('/categories') })
  const copy = useMutation({
    mutationFn: () => api<Created>(`/courses/${course.id}/copy`, { method: 'POST' }),
    onSuccess: ({ id }) => void navigate(`/teach/${id}`),
  })

  return (
    <div className="space-y-4">
      <ErrorNote error={change.error ?? copy.error} />
      {change.isSuccess && <p role="status" className="text-sm">Đã lưu thay đổi.</p>}
      <Panel title="Tên khóa">
        <form className="flex flex-wrap items-end gap-3"
          onSubmit={onSubmit((data) => change.mutate({ path: '/title', method: 'PUT', body: { title: field(data, 'title') } }))}>
          <div className="min-w-60 flex-1">
            <TextField key={course.title} label="Tên khóa học" name="title" maxLength={200} defaultValue={course.title} required />
          </div>
          <Button type="submit" variant="outline" disabled={change.isPending}>Đổi tên</Button>
        </form>
      </Panel>
      <CourseIntroForm course={course} change={change} />
      <Panel title="Phân loại">
        <Field label="Danh mục">
          {(id) => (
            <Select id={id} value={course.categoryId ?? ''} onChange={(e) => change.mutate({ path: '/category', method: 'PUT', body: { categoryId: e.target.value || null } })}>
              <option value="">Chưa phân loại</option>
              {categories.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </Select>
          )}
        </Field>
        <form className="mt-3 flex flex-wrap items-end gap-3" onSubmit={onSubmit((data) => change.mutate({ path: '/category', method: 'PUT', body: { categoryId: course.categoryId, subject: field(data, 'subject') } }))}>
          <TextField key={course.subject} label="Môn học" name="subject" maxLength={50} defaultValue={course.subject} />
          <Button type="submit" variant="outline">Lưu môn</Button>
        </form>
      </Panel>
      <Panel title="Mã lớp">
        <p className="mb-3">
          {course.enrollmentCode
            ? <>Học viên cần mã <strong className="font-mono text-lg tracking-wider">{course.enrollmentCode}</strong> để đăng ký.</>
            : 'Ai cũng đăng ký được.'}
        </p>
        <div className="flex flex-wrap gap-2">
          <Button variant="outline" onClick={() => change.mutate({ path: '/enrollment-code', method: 'POST' })}>
            {course.enrollmentCode ? 'Đổi mã' : 'Yêu cầu mã lớp'}
          </Button>
          {course.enrollmentCode && (
            <Button variant="ghost" onClick={() => change.mutate({ path: '/enrollment-code', method: 'DELETE' })}>Bỏ mã</Button>
          )}
        </div>
      </Panel>
      <Members courseId={course.id} />
      <Panel title="Nhân bản cho học kỳ mới">
        <p className="mb-3 text-muted-foreground">Chép chương, bài và file thành một khóa nháp mới. Không chép trợ giảng, mã lớp và bài tập.</p>
        <Button variant="outline" onClick={() => copy.mutate()} disabled={copy.isPending}>Nhân bản khóa</Button>
      </Panel>
    </div>
  )
}
