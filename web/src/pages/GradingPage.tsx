import { GradingInbox } from '@/features/assignments'
import { PageHeader } from '@/shared/ui/layout'

export default function GradingPage() {
  return (
    <>
      <PageHeader title="Chấm bài" description="Bài nộp của mọi khóa bạn dạy hoặc hỗ trợ, cũ nhất trước." />
      <GradingInbox />
    </>
  )
}
