import { useQuery } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import { QueryView } from '@/shared/ui/states'
import { QuestionInput } from './QuestionInput'
import type { Attempt } from './types'

/** Đề và câu trả lời của một lượt đã nộp. Server không gửi đáp án đúng, nên chỉ xem lại được bài của mình. */
export function AttemptReview({ attemptId }: { attemptId: string }) {
  const attempt = useQuery({ queryKey: ['attempt', attemptId], queryFn: () => api<Attempt>(`/attempts/${attemptId}`) })

  return (
    <QueryView query={attempt}>
      {(data) => (
        <div className="space-y-3">
          {data.questions.map((question, index) => (
            <QuestionInput key={question.questionId} index={index} question={question} value={data.answers[question.questionId]} readOnly />
          ))}
        </div>
      )}
    </QueryView>
  )
}
