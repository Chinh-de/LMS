import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { api } from '@/shared/api/http'
import { AiText } from '@/shared/ui/ai-text'
import { Button } from '@/shared/ui/button'
import { formatDateTime } from '@/shared/lib/format'
import { ErrorNote, QueryView } from '@/shared/ui/states'
import { QuestionInput } from './QuestionInput'
import type { Attempt } from './types'
import { useAttempt } from './useAttempt'

/** Đủ thưa để không vẽ lại liên tục, đủ dày để giờ mở hiện nút gần đúng giờ. */
const CLOCK_TICK_MS = 15_000

const SAVE_TEXT = { idle: '', saving: 'Đang lưu', saved: 'Đã lưu', error: 'Chưa lưu được, đang thử lại' }
const clock = (seconds: number) => `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`

type Summary = {
  title: string
  durationMinutes: number
  questionCount: number
  passPercent: number
  attemptsAllowed: number
  attemptsUsed: number
  grade: number | null
  passed: boolean
  inProgress: boolean
  opensAt: string | null
  closesAt: string | null
}

export function QuizPanel({ courseId, quizId, onGraded }: { courseId: string; quizId: string; onGraded: () => void }) {
  const client = useQueryClient()
  const [attempt, setAttempt] = useState<Attempt | null>(null)
  // Cập nhật định kỳ để tới giờ mở hay đóng thì nút đổi theo mà không cần tải lại trang;
  // server vẫn kiểm tra lại khi bắt đầu
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), CLOCK_TICK_MS)
    return () => window.clearInterval(timer)
  }, [])
  const summaryKey = ['quiz-summary', courseId, quizId]
  const summary = useQuery({ queryKey: summaryKey, queryFn: () => api<Summary>(`/courses/${courseId}/quizzes/${quizId}/summary`) })
  // Server trả lại lượt đang dở nếu có, nên bấm lại sau khi rớt mạng không mất bài
  const start = useMutation({
    mutationFn: () => api<Attempt>(`/courses/${courseId}/quizzes/${quizId}/attempts`, { method: 'POST' }),
    onSuccess: setAttempt,
  })

  if (attempt && !attempt.submittedAt) {
    return (
      <Running
        key={attempt.attemptId}
        attempt={attempt}
        onSubmitted={(result) => {
          setAttempt(result)
          void client.invalidateQueries({ queryKey: summaryKey })
          onGraded()
        }}
      />
    )
  }
  return (
    <div className="space-y-4">
      {attempt && (
        <div role="status" className="rounded-xl border-[3px] border-border-strong bg-muted p-5 shadow-clay">
          <p className="font-heading text-2xl font-bold">Lượt {attempt.number}: {attempt.scorePercent}%</p>
          <p className="text-muted-foreground">Nếu đạt, bài học sẽ được đánh dấu hoàn thành sau vài giây.</p>
        </div>
      )}
      {attempt && <AiText key={attempt.attemptId} path={`/attempts/${attempt.attemptId}/feedback`} label="Nhận xét bài làm bằng AI" />}
      <QueryView query={summary}>
        {(info) => {
          const left = info.attemptsAllowed - info.attemptsUsed
          const notOpen = info.opensAt !== null && new Date(info.opensAt).getTime() > now
          // Đúng giờ đóng cũng là đã đóng, giống Quiz.requireOpen ở server
          const closed = info.closesAt !== null && new Date(info.closesAt).getTime() <= now
          const minutesLeft = info.closesAt === null ? null : Math.ceil((new Date(info.closesAt).getTime() - now) / 60_000)
          const short = !closed && !info.inProgress && minutesLeft !== null && minutesLeft < info.durationMinutes
          return (
            <div className="space-y-3">
              <p>{info.questionCount} câu, {info.durationMinutes} phút, đạt từ {info.passPercent}%. Còn {Math.max(left, 0)}/{info.attemptsAllowed} lượt.</p>
              {(info.opensAt || info.closesAt) && (
                <p className="text-sm text-muted-foreground">
                  {info.opensAt && `Mở lúc ${formatDateTime(info.opensAt)}. `}
                  {info.closesAt && `Đóng lúc ${formatDateTime(info.closesAt)}; lượt bắt đầu sát giờ đóng chỉ được làm đến giờ đóng.`}
                </p>
              )}
              {info.grade !== null && <p className="font-bold">Điểm của bạn: {info.grade}%, {info.passed ? 'đạt' : 'chưa đạt'}.</p>}
              {short && (
                <p role="alert" className="font-bold">
                  Chỉ còn {minutesLeft} phút trước giờ đóng, ít hơn thời gian làm bài {info.durationMinutes} phút. Bắt đầu bây giờ vẫn tính một lượt.
                </p>
              )}
              {!info.inProgress && notOpen ? (
                <p className="font-bold">Bài kiểm tra chưa mở.</p>
              ) : !info.inProgress && closed ? (
                <p className="font-bold">Bài kiểm tra đã đóng.</p>
              ) : info.inProgress || left > 0 ? (
                <Button onClick={() => start.mutate()} disabled={start.isPending}>
                  {info.inProgress ? 'Làm tiếp' : info.attemptsUsed > 0 ? 'Làm lại' : 'Bắt đầu làm bài'}
                </Button>
              ) : (
                <p className="text-muted-foreground">Bạn đã dùng hết lượt. Liên hệ giảng viên nếu cần thêm lượt.</p>
              )}
            </div>
          )
        }}
      </QueryView>
      <ErrorNote error={start.error} />
    </div>
  )
}

function Running({ attempt, onSubmitted }: { attempt: Attempt; onSubmitted: (result: Attempt) => void }) {
  const { answers, answer, saveState, remaining, submit } = useAttempt(attempt, onSubmitted)

  return (
    <form
      className="space-y-4"
      onSubmit={(event) => {
        event.preventDefault()
        const unanswered = attempt.questions.filter((q) => !answers[q.questionId]).length
        if (unanswered === 0 || window.confirm(`Còn ${unanswered} câu chưa trả lời. Nộp bài?`)) submit.mutate()
      }}
    >
      <div className="sticky top-0 z-10 flex flex-wrap items-center justify-between gap-2 border-b border-border bg-background py-2">
        <p className="font-bold">
          {attempt.title}, lượt {attempt.number}
        </p>
        <p className="flex items-center gap-3">
          <span aria-live="polite" className="text-sm text-muted-foreground">{SAVE_TEXT[saveState]}</span>
          <span role="timer" className={`rounded-md border-2 border-border-strong px-2 font-bold tabular-nums ${remaining <= 60 ? 'bg-tint-peach' : ''}`}>
            Còn {clock(remaining)}
          </span>
        </p>
      </div>
      {attempt.questions.map((question, index) => (
        <QuestionInput key={question.questionId} index={index} question={question} value={answers[question.questionId]} onChange={(value) => answer(question.questionId, value)} />
      ))}
      <ErrorNote error={submit.error} />
      <Button type="submit" disabled={submit.isPending}>
        {submit.isPending ? 'Đang nộp' : 'Nộp bài'}
      </Button>
    </form>
  )
}
