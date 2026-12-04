import { OrderHistory } from '@/features/payment'
import { PageHeader } from '@/shared/ui/layout'

export default function OrdersPage() {
  return (
    <>
      <PageHeader title="Đơn hàng" description="Các đơn bạn đã tạo." />
      <OrderHistory />
    </>
  )
}
