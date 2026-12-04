import { TeachingList } from '@/features/authoring'
import { TeachingOverview } from '@/features/report'
import { can } from '@/shared/lib/access'
import { PageHeader } from '@/shared/ui/layout'
import { useProfile } from './session'
import { AssistantTabs } from './AssistantTabs'

export default function TeachPage() {
  const { profile } = useProfile()
  const teaches = can(profile, 'COURSE_CREATE')
  return (
    <>
      <PageHeader
        title={teaches ? 'Khóa tôi dạy' : 'Khóa tôi hỗ trợ'}
        description={teaches ? 'Soạn nội dung, ra đề, chấm bài và theo dõi lớp.' : 'Chấm bài tập và trả lời hỏi đáp trong khóa được phân công.'}
      />
      <AssistantTabs />
      <div className="space-y-5">
        {teaches && <TeachingOverview />}
        <TeachingList canCreate={teaches} />
      </div>
    </>
  )
}
