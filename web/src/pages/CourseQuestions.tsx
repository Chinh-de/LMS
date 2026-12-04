import { useState } from 'react'
import { Discussion } from '@/features/discussion'
import type { CourseTree } from '@/shared/api/types'
import { Field, Select } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { Empty } from '@/shared/ui/states'

/** Người dạy xem và trả lời hỏi đáp theo bài mà không cần đăng ký học. */
export function CourseQuestions({ course, userId }: { course: CourseTree; userId: string }) {
  const lessons = course.sections.flatMap((section) => section.lessons)
  const [chosen, setChosen] = useState('')
  const lessonId = chosen || lessons[0]?.id
  if (!lessonId) return <Empty title="Khóa chưa có bài học nào" />

  return (
    <Panel title="Hỏi đáp theo bài học">
      <Field label="Bài học">
        {(id) => (
          <Select id={id} value={lessonId} onChange={(e) => setChosen(e.target.value)}>
            {lessons.map((lesson) => <option key={lesson.id} value={lesson.id}>{lesson.title}</option>)}
          </Select>
        )}
      </Field>
      <div className="mt-4">
        <Discussion key={lessonId} courseId={course.id} lessonId={lessonId} userId={userId} prompt="Đăng lưu ý cho lớp về bài này" />
      </div>
    </Panel>
  )
}
