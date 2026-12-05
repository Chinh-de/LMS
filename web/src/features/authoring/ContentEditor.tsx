import { useState } from 'react'
import type { CourseTree } from '@/shared/api/types'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote } from '@/shared/ui/states'
import { LessonForm } from './LessonForm'
import { LessonRow } from './LessonRow'
import { moved, useCourseChange } from './useCourseTree'

export function ContentEditor({ course }: { course: CourseTree }) {
  const change = useCourseChange(course.id)
  const [adding, setAdding] = useState<string | null>(null)
  const [renaming, setRenaming] = useState<string | null>(null)
  const moveSection = (index: number, delta: number) =>
    change.mutate({ path: '/sections/order', method: 'PUT', body: { ids: moved(sectionIds, index, delta) } })
  const sectionIds = course.sections.map((s) => s.id)

  return (
    <div className="space-y-4">
      <ErrorNote error={change.error} />
      {course.sections.map((section, sectionIndex) => (
        <Panel
          key={section.id}
          title={section.title}
          actions={
            <div className="flex flex-wrap gap-1">
              {sectionIndex > 0 && (
                <Button variant="ghost" size="sm" aria-label={`Đưa ${section.title} lên`} onClick={() => moveSection(sectionIndex, -1)}>Đưa lên</Button>
              )}
              {sectionIndex < sectionIds.length - 1 && (
                <Button variant="ghost" size="sm" aria-label={`Đưa ${section.title} xuống`} onClick={() => moveSection(sectionIndex, 1)}>Đưa xuống</Button>
              )}
              <Button variant="ghost" size="sm" aria-label={`Đổi tên ${section.title}`} onClick={() => setRenaming(section.id)}>Đổi tên</Button>
              <Button variant="ghost" size="sm" onClick={() => window.confirm(`Xóa chương "${section.title}" và các bài trong đó?`) && change.mutate({ path: `/sections/${section.id}`, method: 'DELETE' })}>Xóa chương</Button>
            </div>
          }
        >
          {renaming === section.id && (
            <form className="mb-3 flex flex-wrap items-end gap-2"
              onSubmit={onSubmit((data) => change.mutate(
                { path: `/sections/${section.id}`, method: 'PUT', body: { title: field(data, 'sectionTitle') } },
                { onSuccess: () => setRenaming(null) },
              ))}>
              <div className="min-w-60 flex-1"><TextField label="Tên chương" name="sectionTitle" maxLength={200} defaultValue={section.title} required /></div>
              <Button type="submit" variant="outline" size="sm" disabled={change.isPending}>Lưu tên</Button>
              <Button type="button" variant="ghost" size="sm" onClick={() => setRenaming(null)}>Hủy</Button>
            </form>
          )}
          <ul className="divide-y divide-border">
            {section.lessons.map((lesson, index) => (
              <LessonRow
                key={lesson.id}
                courseId={course.id}
                lesson={lesson}
                isFirst={index === 0}
                isLast={index === section.lessons.length - 1}
                onMove={(delta) => change.mutate({ path: `/sections/${section.id}/lessons/order`, method: 'PUT', body: { ids: moved(section.lessons.map((l) => l.id), index, delta) } })}
              />
            ))}
          </ul>
          {adding === section.id ? (
            <LessonForm
              courseId={course.id}
              pending={change.isPending}
              onSave={(draft) => change.mutate({ path: `/sections/${section.id}/lessons`, method: 'POST', body: draft }, { onSuccess: () => setAdding(null) })}
            />
          ) : (
            <Button variant="outline" size="sm" className="mt-3" onClick={() => setAdding(section.id)}>Thêm bài</Button>
          )}
        </Panel>
      ))}
      <form
        className="surface flex flex-wrap items-end gap-3 p-4"
        onSubmit={onSubmit((data, form) => change.mutate({ path: '/sections', method: 'POST', body: { title: field(data, 'title') } }, { onSuccess: () => form.reset() }))}
      >
        <div className="min-w-60 flex-1">
          <TextField label="Chương mới" name="title" maxLength={200} required />
        </div>
        <Button type="submit" variant="outline">Thêm chương</Button>
      </form>
    </div>
  )
}
