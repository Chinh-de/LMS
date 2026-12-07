import { useQueryClient } from '@tanstack/react-query'
import { Link, useSearchParams } from 'react-router'
import { Button } from '@/shared/ui/button'
import { Empty, QueryView } from '@/shared/ui/states'
import { useOrder } from './queries'

const POLL_MS = 3000
const MAX_POLLS = 10

/** Hỏi lại đơn mỗi vài giây khi còn PENDING (webhook có thể đến chậm), tối đa MAX_POLLS lần. */
export function PaymentResult() {
  const orderId = useSearchParams()[0].get('orderId') ?? ''
  const client = useQueryClient()
  const query = useOrder(orderId, (order, count) => (order?.status === 'PENDING' && count <= MAX_POLLS ? POLL_MS : false))
  // dataUpdatedAt đổi sau mỗi lần tải, kể cả khi dữ liệu y nguyên: nhờ đó màn hình vẽ lại để thấy đã đủ số lần
  const loads = query.dataUpdatedAt > 0 ? (client.getQueryState(['payment', 'order', orderId])?.dataUpdateCount ?? 0) : 0
  const stopped = loads > MAX_POLLS
  if (orderId === '') return <Empty title="Thiếu mã đơn hàng">Hãy mở lại từ trang Đơn hàng.</Empty>

  return (
    <QueryView query={query}>
      {(order) => {
        const back = (label: string, variant: 'default' | 'outline' = 'default') => (
          <Button asChild variant={variant}><Link to={`/checkout/${order.courseId}`}>{label}</Link></Button>
        )
        return (
          <div className="surface space-y-3 px-6 py-8 text-center">
            <p className="text-sm text-muted-foreground">{order.courseTitle}</p>
            {order.status === 'PAID' && (
              <>
                <h2 className="font-heading text-2xl font-bold">Thanh toán thành công</h2>
                <Button asChild><Link to={`/learn/${order.courseId}`}>Vào học</Link></Button>
              </>
            )}
            {order.status === 'FAILED' && (
              <>
                <h2 className="font-heading text-2xl font-bold">Thanh toán thất bại</h2>
                {back('Thử lại')}
              </>
            )}
            {order.status === 'EXPIRED' && (
              <>
                <h2 className="font-heading text-2xl font-bold">Đơn hàng đã hết hạn</h2>
                {back('Mua lại')}
              </>
            )}
            {order.status === 'PENDING' && (
              <>
                <h2 className="font-heading text-2xl font-bold">Đang chờ xác nhận thanh toán</h2>
                {stopped && (
                  <>
                    <p>Chưa nhận được kết quả từ cổng thanh toán. Bạn có thể kiểm tra lại sau ít phút.</p>
                    <Button variant="outline" onClick={() => void query.refetch()}>Kiểm tra lại</Button>
                  </>
                )}
              </>
            )}
          </div>
        )
      }}
    </QueryView>
  )
}
