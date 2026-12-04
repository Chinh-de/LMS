import { CouponAdmin } from '@/features/promotion'
import { PageHeader } from '@/shared/ui/layout'

export default function AdminCouponsPage() {
  return (
    <>
      <PageHeader title="Mã giảm giá" description="Tạo và tắt mã giảm giá." />
      <CouponAdmin />
    </>
  )
}
