import { useParams, useSearchParams } from 'react-router'
import { GradingBoard } from '@/features/assignments'
import { ContentEditor, CourseSettings, useCourseChange, useCourseTree } from '@/features/authoring'
import { QuestionBank, QuizBuilder } from '@/features/bank'
import { CourseReport } from '@/features/report'
import type { CourseTree } from '@/shared/api/types'
import { Button } from '@/shared/ui/button'
import { PageHeader } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'

const TABS = { content: 'Nội dung', questions: 'Câu hỏi', quizzes: 'Kiểm tra', assignments: 'Bài tập', report: 'Báo cáo', settings: 'Cài đặt' }
type Tab = keyof typeof TABS

export default function TeachCoursePage() {
  const { courseId = '' } = useParams()
  const course = useCourseTree(courseId)
  return <QueryView query={course}>{(data) => <Workspace course={data} />}</QueryView>
}

function Workspace({ course }: { course: CourseTree }) {
  const [params, setParams] = useSearchParams()
  const requested = params.get('tab') as Tab
  const tab: Tab = requested in TABS ? requested : 'content'
  const change = useCourseChange(course.id)
  const published = course.status === 'PUBLISHED'

  return (
    <>
      <PageHeader
        title={course.title}
        description={published ? 'Đã xuất bản, học viên đang nhìn thấy.' : 'Bản nháp, học viên chưa nhìn thấy.'}
        actions={
          <Button variant={published ? 'outline' : 'default'} disabled={change.isPending}
            onClick={() => change.mutate({ path: published ? '/unpublish' : '/publish', method: 'POST' })}>
            {published ? 'Tạm ẩn khóa' : 'Xuất bản'}
          </Button>
        }
      />
      <ErrorNote error={change.error} />
      <nav aria-label="Quản lý khóa" className="mb-5 flex flex-wrap gap-1 border-b border-border pb-2">
        {Object.entries(TABS).map(([key, label]) => (
          <Button key={key} variant="ghost" aria-current={tab === key ? 'page' : undefined} className="aria-[current=page]:bg-secondary" onClick={() => setParams({ tab: key })}>
            {label}
          </Button>
        ))}
      </nav>
      {tab === 'content' && <ContentEditor course={course} />}
      {tab === 'questions' && <QuestionBank courseId={course.id} />}
      {tab === 'quizzes' && <QuizBuilder courseId={course.id} />}
      {tab === 'assignments' && <GradingBoard courseId={course.id} />}
      {tab === 'report' && <CourseReport courseId={course.id} />}
      {tab === 'settings' && <CourseSettings course={course} />}
    </>
  )
}
