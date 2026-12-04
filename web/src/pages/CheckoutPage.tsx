import { Checkout } from '@/features/payment'
import { PageHeader } from '@/shared/ui/layout'

export default function CheckoutPage() {
  return (
    <>
      <PageHeader title="Thanh toán" description="Xác nhận khóa học và số tiền phải trả." />
      <Checkout />
    </>
  )
}
