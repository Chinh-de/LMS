import { ReviewModeration } from '@/features/review'
import { PageHeader } from '@/shared/ui/layout'

export default function AdminReviewsPage() {
  return (
    <>
      <PageHeader title="Đánh giá" description="Ẩn đánh giá vi phạm." />
      <ReviewModeration />
    </>
  )
}
