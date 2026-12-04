import { QuestionInbox } from '@/features/discussion'
import { PageHeader } from '@/shared/ui/layout'
import { AssistantTabs } from './AssistantTabs'

export default function QuestionsPage() {
  return (
    <>
      <PageHeader title="Hỏi đáp lớp học" description="Câu hỏi của học viên trong các khóa bạn dạy hoặc hỗ trợ." />
      <AssistantTabs />
      <QuestionInbox />
    </>
  )
}
