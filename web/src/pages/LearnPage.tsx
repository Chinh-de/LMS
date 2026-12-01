import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useParams, useSearchParams } from 'react-router'
import { StudentAssignments } from '@/features/assignments'
import { useProfile } from '@/features/auth'
import { Discussion } from '@/features/discussion'
import { LessonOutline, LessonView } from '@/features/learning'
import { QuizPanel } from '@/features/quiz'
import { api } from '@/shared/api/http'
import type { LearningPage } from '@/shared/api/types'
import { Button } from '@/shared/ui/button'
import { ProgressBar } from '@/shared/ui/layout'
import { Empty, QueryView } from '@/shared/ui/states'

export default function LearnPage() {
  const { courseId = '' } = useParams()
  const [params, setParams] = useSearchParams()
  const { profile } = useProfile()
  const client = useQueryClient()
  const learning = useQuery({ queryKey: ['learning', courseId], queryFn: () => api<LearningPage>(`/courses/${courseId}/learning`) })
  const showAssignments = params.get('view') === 'assignments'
  // Chấm bài chạy bất đồng bộ: đọc lại vài lần để thấy bài học được đánh dấu hoàn thành
  const refreshSoon = () => [1000, 3000, 6000].forEach((delay) => window.setTimeout(() => void client.invalidateQueries({ queryKey: ['learning', courseId] }), delay))

  return (
    <QueryView query={learning}>
      {(data) => {
        const open = data.lessons.filter((l) => !l.lockReason)
        const current = open.find((l) => l.lessonId === params.get('lesson')) ?? open.find((l) => !l.completed) ?? open[0]
        return (
          <div className="grid gap-6 lg:grid-cols-[19rem_minmax(0,1fr)]">
            <aside className="space-y-4 lg:border-r lg:border-border lg:pr-4">
              <p className="font-heading text-xl font-bold break-words">{data.title}</p>
              <ProgressBar percent={data.progressPercent} label="Tiến độ khóa học" />
              <Button variant="outline" size="sm" aria-pressed={showAssignments} onClick={() => setParams(showAssignments ? {} : { view: 'assignments' })}>
                {showAssignments ? 'Quay lại bài học' : 'Bài tập của khóa'}
              </Button>
              <details open className="lg:block">
                <summary className="cursor-pointer py-2 font-bold lg:hidden">Mục lục</summary>
                <LessonOutline lessons={data.lessons} currentId={showAssignments ? undefined : current?.lessonId} />
              </details>
            </aside>
            <div className="min-w-0 space-y-8">
              {showAssignments ? (
                <StudentAssignments courseId={courseId} />
              ) : current ? (
                <>
                  <LessonView
                    key={current.lessonId}
                    courseId={courseId}
                    enrollmentId={data.enrollmentId}
                    lesson={current}
                    renderQuiz={(quizId) => <QuizPanel courseId={courseId} quizId={quizId} onGraded={refreshSoon} />}
                  />
                  {profile && <Discussion key={`qa-${current.lessonId}`} courseId={courseId} lessonId={current.lessonId} userId={profile.id} />}
                </>
              ) : (
                <Empty title="Chưa có bài nào mở">Hãy quay lại vào thời gian giảng viên đã hẹn.</Empty>
              )}
            </div>
          </div>
        )
      }}
    </QueryView>
  )
}
