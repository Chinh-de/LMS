import { TeachingList } from '@/features/authoring'
import { PageHeader } from '@/shared/ui/layout'

export default function TeachPage() {
  return (
    <>
      <PageHeader title="Giảng dạy" description="Các khóa bạn là giảng viên hoặc trợ giảng." />
      <TeachingList />
    </>
  )
}
