import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useParams, useSearchParams } from 'react-router'
import { StudentAssignments } from '@/features/assignments'
import { useProfile } from '@/features/auth'
import { FlashcardEntry } from '@/features/flashcard'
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
  // Chấm bài chạy bất đồng bộ: đọc lại vài lần để thấy bài học được đánh dấu hoàn thành
  const refreshSoon = () => [1000, 3000, 6000].forEach((delay) => window.setTimeout(() => void client.invalidateQueries({ queryKey: ['learning', courseId] }), delay))

  return (
    <QueryView query={learning}>
      {(data) => (
        <Workspace key={courseId} data={data} courseId={courseId} params={params} setParams={setParams} userId={profile?.id} onGraded={refreshSoon} />
      )}
    </QueryView>
  )
}

type WorkspaceProps = {
  data: LearningPage
  courseId: string
  params: URLSearchParams
  setParams: (next: Record<string, string>) => void
  userId?: string
  onGraded: () => void
}

function Workspace({ data, courseId, params, setParams, userId, onGraded }: WorkspaceProps) {
  const showAssignments = params.get('view') === 'assignments'
  const open = data.lessons.filter((l) => !l.lockReason)
  // Chốt bài mở đầu một lần: hoàn thành một bài không được tự nhảy sang bài khác
  const [initialId] = useState(() => (open.find((l) => !l.completed) ?? open[0])?.lessonId)
  const wanted = params.get('lesson') ?? initialId
  const current = open.find((l) => l.lessonId === wanted) ?? open[0]
  const next = current && open.find((l) => l.position === current.position + 1)

  return (
    <div className="grid gap-6 lg:grid-cols-[19rem_minmax(0,1fr)]">
      <aside className="surface h-fit space-y-4 p-4">
        <p className="font-heading text-xl font-bold break-words">{data.title}</p>
        <ProgressBar percent={data.progressPercent} label="Tiến độ khóa học" />
        <Button variant="outline" size="sm" aria-pressed={showAssignments} onClick={() => setParams(showAssignments ? {} : { view: 'assignments' })}>
          {showAssignments ? 'Quay lại bài học' : 'Bài tập của khóa'}
        </Button>
        <FlashcardEntry courseId={courseId} />
        <details open>
          <summary className="cursor-pointer py-2 font-bold lg:hidden">Mục lục</summary>
          <LessonOutline lessons={data.lessons} currentId={showAssignments ? undefined : current?.lessonId} />
        </details>
      </aside>
      <div className="surface h-fit min-w-0 space-y-8 p-4 sm:p-6">
        {showAssignments ? (
          <StudentAssignments courseId={courseId} />
        ) : current ? (
          <>
            <LessonView
              key={current.lessonId}
              courseId={courseId}
              enrollmentId={data.enrollmentId}
              lesson={current}
              renderQuiz={(quizId) => <QuizPanel courseId={courseId} quizId={quizId} onGraded={onGraded} />}
            />
            {current.completed && next && (
              <Button variant="secondary" onClick={() => setParams({ lesson: next.lessonId })}>
                Bài tiếp theo: {next.title.length > 40 ? `${next.title.slice(0, 40)}…` : next.title}
              </Button>
            )}
            {userId && <Discussion key={`qa-${current.lessonId}`} courseId={courseId} lessonId={current.lessonId} userId={userId} />}
          </>
        ) : (
          <Empty title="Chưa có bài nào mở">Hãy quay lại vào thời gian giảng viên đã hẹn.</Empty>
        )}
      </div>
    </div>
  )
}
