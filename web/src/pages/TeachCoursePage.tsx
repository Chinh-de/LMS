import { useParams, useSearchParams } from 'react-router'
import { GradingBoard } from '@/features/assignments'
import { ContentEditor, CourseSettings, useCourseChange, useCourseTree } from '@/features/authoring'
import { QuestionBank, QuizBuilder } from '@/features/bank'
import { FlashcardManageLink } from '@/features/flashcard'
import { CoursePriceSetting } from '@/features/payment'
import { CourseReport } from '@/features/report'
import type { CoursePermission, CourseTree } from '@/shared/api/types'
import { CourseQuestions } from './CourseQuestions'
import { useProfile } from './session'
import { Button } from '@/shared/ui/button'
import { PageHeader } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'

// Mỗi tab cần một quyền trong khóa
const TABS = {
  content: ['Nội dung', 'COURSE_MANAGE'],
  questions: ['Câu hỏi', 'COURSE_MANAGE'],
  quizzes: ['Kiểm tra', 'COURSE_MANAGE'],
  assignments: ['Bài tập', 'SUBMISSION_GRADE'],
  discussion: ['Hỏi đáp', 'DISCUSSION_MODERATE'],
  report: ['Báo cáo', 'REPORT_VIEW'],
  settings: ['Cài đặt', 'COURSE_MANAGE'],
} as const satisfies Record<string, readonly [string, CoursePermission]>
type Tab = keyof typeof TABS

export default function TeachCoursePage() {
  const { courseId = '' } = useParams()
  const course = useCourseTree(courseId)
  return <QueryView query={course}>{(data) => <Workspace course={data} />}</QueryView>
}

function Workspace({ course }: { course: CourseTree }) {
  const [params, setParams] = useSearchParams()
  const { profile } = useProfile()
  const tabs = (Object.keys(TABS) as Tab[]).filter((key) => course.permissions.includes(TABS[key][1]))
  const requested = params.get('tab') as Tab
  const tab = tabs.includes(requested) ? requested : tabs[0]
  const manages = course.permissions.includes('COURSE_MANAGE')
  const change = useCourseChange(course.id)
  const published = course.status === 'PUBLISHED'

  return (
    <>
      <PageHeader
        title={course.title}
        description={`${manages ? '' : 'Bạn là trợ giảng. '}${published ? 'Đã xuất bản, học viên đang nhìn thấy.' : 'Bản nháp, học viên chưa nhìn thấy.'}`}
        actions={
          manages && <Button variant={published ? 'outline' : 'default'} disabled={change.isPending}
            onClick={() => change.mutate({ path: published ? '/unpublish' : '/publish', method: 'POST' })}>
            {published ? 'Tạm ẩn khóa' : 'Xuất bản'}
          </Button>
        }
      />
      <ErrorNote error={change.error} />
      <nav aria-label="Quản lý khóa" className="surface mb-5 flex flex-wrap gap-1 p-2">
        {tabs.map((key) => (
          <Button key={key} variant="ghost" aria-current={tab === key ? 'page' : undefined} className="aria-[current=page]:bg-secondary" onClick={() => setParams({ tab: key })}>
            {TABS[key][0]}
          </Button>
        ))}
      </nav>
      {tab === 'content' && <ContentEditor course={course} />}
      {tab === 'questions' && (
        <QuestionBank
          courseId={course.id}
          lessons={course.sections.flatMap((section) => section.lessons)
            .filter((lesson) => lesson.type === 'ARTICLE')
            .map((lesson) => ({ id: lesson.id, title: lesson.title, markdown: lesson.data.markdown ?? '' }))}
          documents={sourceDocuments(course)}
        />
      )}
      {tab === 'quizzes' && <QuizBuilder courseId={course.id} />}
      {tab === 'assignments' && <GradingBoard courseId={course.id} canAssign={manages} />}
      {tab === 'discussion' && profile && <CourseQuestions course={course} userId={profile.id} />}
      {tab === 'report' && <CourseReport courseId={course.id} />}
      {tab === 'settings' && (
        <div className="space-y-5">
          <CourseSettings course={course} />
          <CoursePriceSetting courseId={course.id} />
          <FlashcardManageLink courseId={course.id} />
        </div>
      )}
    </>
  )
}

/** Tài liệu PDF của khóa: file của bài tài liệu và file đính kèm có đuôi .pdf. Server kiểm tra lại loại file. */
function sourceDocuments(course: CourseTree) {
  const lessons = course.sections.flatMap((section) => section.lessons)
  const fromLessons = lessons
    .filter((lesson) => lesson.type === 'DOCUMENT' && lesson.data.assetId)
    .map((lesson) => ({ assetId: lesson.data.assetId, title: lesson.title }))
  const attached = lessons.flatMap((lesson) => lesson.attachments)
    .filter((file) => file.name.toLowerCase().endsWith('.pdf'))
    .map((file) => ({ assetId: file.assetId, title: file.name }))
  // Một file có thể vừa là bài tài liệu vừa được đính kèm nơi khác
  return [...fromLessons, ...attached].filter((doc, index, all) => all.findIndex((d) => d.assetId === doc.assetId) === index)
}
