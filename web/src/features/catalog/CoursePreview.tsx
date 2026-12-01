import { useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import Markdown from 'react-markdown'
import { api } from '@/shared/api/http'
import type { LessonType } from '@/shared/api/types'
import { Panel } from '@/shared/ui/layout'
import { QueryView } from '@/shared/ui/states'
import { CourseCover } from './CourseCard'

type Preview = {
  id: string
  title: string
  summary: string
  description: string
  categoryName: string | null
  coverUrl: string | null
  instructors: string[]
  requiresCode: boolean
  sections: { title: string; lessons: { title: string; type: LessonType }[] }[]
}

const TYPE: Record<LessonType, string> = { VIDEO: 'Video', ARTICLE: 'Bài đọc', DOCUMENT: 'Tài liệu', QUIZ: 'Kiểm tra' }

/** Trang giới thiệu khóa. Trang ghép nút hành động vì nó phụ thuộc người xem. */
export function CoursePreview({ courseId, renderAction }: { courseId: string; renderAction: (requiresCode: boolean) => ReactNode }) {
  const query = useQuery({ queryKey: ['preview', courseId], queryFn: () => api<Preview>(`/courses/${courseId}/preview`) })

  return (
    <QueryView query={query}>
      {(course) => {
        const lessonCount = course.sections.reduce((total, section) => total + section.lessons.length, 0)
        return (
          <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_22rem]">
            <div className="min-w-0 space-y-6">
              <header className="banner px-5 py-6">
                {course.categoryName && <p className="mb-2 font-bold">{course.categoryName}</p>}
                <h1 className="text-3xl font-bold break-words sm:text-4xl">{course.title}</h1>
                {course.summary && <p className="mt-3 max-w-[65ch] text-lg">{course.summary}</p>}
                {course.instructors.length > 0 && <p className="mt-3">Giảng viên: <strong>{course.instructors.join(', ')}</strong></p>}
              </header>
              {course.description && (
                <Panel title="Về khóa học">
                  <div className="prose-lesson max-w-[65ch]"><Markdown>{course.description}</Markdown></div>
                </Panel>
              )}
              <Panel title={`Nội dung khóa học (${lessonCount} bài)`}>
                <div className="space-y-4">
                  {course.sections.map((section, index) => (
                    <section key={index}>
                      <h3 className="mb-1 font-bold">{section.title}</h3>
                      <ul className="divide-y divide-border">
                        {section.lessons.map((lesson, position) => (
                          <li key={position} className="flex flex-wrap justify-between gap-2 py-2">
                            <span className="min-w-0 break-words">{lesson.title}</span>
                            <span className="text-sm text-muted-foreground">{TYPE[lesson.type]}</span>
                          </li>
                        ))}
                      </ul>
                    </section>
                  ))}
                </div>
              </Panel>
            </div>
            <aside className="surface order-first h-fit overflow-hidden lg:order-none">
              <CourseCover url={course.coverUrl} title={course.title} />
              <div className="p-4">{renderAction(course.requiresCode)}</div>
            </aside>
          </div>
        )
      }}
    </QueryView>
  )
}
