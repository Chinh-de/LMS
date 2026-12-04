import { PaymentResult } from '@/features/payment'
import { PageHeader } from '@/shared/ui/layout'

export default function PaymentResultPage() {
  return (
    <>
      <PageHeader title="Kết quả thanh toán" description="Trạng thái đơn hàng vừa thanh toán." />
      <PaymentResult />
    </>
  )
}
