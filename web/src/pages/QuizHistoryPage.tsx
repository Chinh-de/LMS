import { QuizHistory } from '@/features/quiz'
import { PageHeader } from '@/shared/ui/layout'

export default function QuizHistoryPage() {
  return (
    <>
      <PageHeader title="Lịch sử làm bài" description="Điểm của từng lượt đã nộp. Đề và đáp án không hiện lại vì câu hỏi còn dùng cho lượt sau." />
      <QuizHistory />
    </>
  )
}
