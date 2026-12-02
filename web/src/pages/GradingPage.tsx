import { GradingInbox } from '@/features/assignments'
import { PageHeader } from '@/shared/ui/layout'
import { AssistantTabs } from './AssistantTabs'

export default function GradingPage() {
  return (
    <>
      <PageHeader title="Chấm bài" description="Bài nộp của mọi khóa bạn dạy hoặc hỗ trợ, cũ nhất trước." />
      <AssistantTabs />
      <GradingInbox />
    </>
  )
}
