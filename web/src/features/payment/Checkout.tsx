import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useEffect } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router'
import { api, ApiError } from '@/shared/api/http'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'
import { formatVnd } from './format'
import { useOrder, usePrice } from './queries'
import type { CreatedOrder, Order } from './types'

const MESSAGES: Record<string, string> = {
  payment_disabled: 'Thanh toán trực tuyến đang tắt. Hãy liên hệ quản trị viên.',
  already_enrolled: 'Bạn đã đăng ký khóa này rồi.',
}

function Problem({ error, courseId }: { error: unknown; courseId: string }) {
  if (!(error instanceof ApiError) || !MESSAGES[error.code]) return <ErrorNote error={error} />
  return (
    <div className="space-y-2">
      <p role="alert" className="rounded-md border-2 border-destructive bg-card px-3 py-2 text-sm text-destructive">{MESSAGES[error.code]}</p>
      {error.code === 'already_enrolled' && <Button asChild><Link to={`/learn/${courseId}`}>Vào học</Link></Button>}
    </div>
  )
}

function Row({ label, value, strong }: { label: string; value: string; strong?: boolean }) {
  return (
    <div className={`flex justify-between gap-4 ${strong ? 'border-t border-border pt-2 text-lg font-bold' : ''}`}>
      <dt>{label}</dt>
      <dd>{value}</dd>
    </div>
  )
}

/** Bước 1: xem giá, nhập mã giảm giá, tạo đơn. Gọi lại với mã khác thì server đổi đơn cũ sang EXPIRED. */
function CreateOrder({ courseId, onCreated }: { courseId: string; onCreated: (order: Order) => void }) {
  const price = usePrice(courseId)
  const create = useMutation({
    mutationFn: (couponCode: string) =>
      api<CreatedOrder>('/orders', { method: 'POST', body: couponCode ? { courseId, couponCode } : { courseId } }),
    onSuccess: (created) => onCreated(created.order),
  })
  return (
    <Panel title="Xác nhận mua khóa">
      <QueryView query={price}>
        {(current) => (
          <form className="max-w-md space-y-3" onSubmit={onSubmit((data) => create.mutate(field(data, 'couponCode')))}>
            <dl><Row label="Giá khóa" value={formatVnd(current.amountVnd)} /></dl>
            <TextField label="Mã giảm giá" name="couponCode" autoComplete="off" hint="Không bắt buộc." />
            <Problem error={create.error} courseId={courseId} />
            <Button type="submit" size="lg" disabled={create.isPending}>Tiếp tục</Button>
          </form>
        )}
      </QueryView>
    </Panel>
  )
}

/** Bước 2: đơn đã tạo. Cổng giả lập có hai nút thay cho trang của cổng thật. */
function PayOrder({ order, onChangeCoupon }: { order: Order; onChangeCoupon: () => void }) {
  const navigate = useNavigate()
  const client = useQueryClient()
  const pay = useMutation({
    mutationFn: (success: boolean) => api<Order>(`/payments/fake/${order.id}`, { method: 'POST', body: { success } }),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: ['payment', 'order', order.id] })
      void navigate(`/payments/result?orderId=${order.id}`)
    },
  })
  return (
    <Panel title={order.courseTitle}>
      <dl className="max-w-md space-y-2">
        <Row label="Giá khóa" value={formatVnd(order.priceVnd)} />
        <Row label={order.couponCode ? `Giảm (${order.couponCode})` : 'Giảm'} value={`-${formatVnd(order.discountVnd).replace('Miễn phí', '0 ₫')}`} />
        <Row label="Phải trả" value={formatVnd(order.amountVnd)} strong />
      </dl>
      <div className="mt-4 space-y-3">
        <ErrorNote error={pay.error} />
        <p className="text-sm text-muted-foreground">Cổng thanh toán giả lập: chọn kết quả để thử luồng mua.</p>
        <div className="flex flex-wrap gap-2">
          <Button disabled={pay.isPending} onClick={() => pay.mutate(true)}>Thanh toán thành công</Button>
          <Button variant="outline" disabled={pay.isPending} onClick={() => pay.mutate(false)}>Thanh toán thất bại</Button>
          <Button variant="ghost" onClick={onChangeCoupon}>Đổi mã giảm giá</Button>
        </div>
      </div>
    </Panel>
  )
}

export function Checkout() {
  const { courseId = '' } = useParams()
  const [params, setParams] = useSearchParams()
  const navigate = useNavigate()
  const orderId = params.get('orderId') ?? ''
  const order = useOrder(orderId)
  const done = order.data !== undefined && order.data.status !== 'PENDING'

  // Đơn đã có kết quả (giá cuối 0 thì PAID ngay) thì không còn gì để thanh toán
  useEffect(() => {
    if (done) void navigate(`/payments/result?orderId=${orderId}`, { replace: true })
  }, [done, navigate, orderId])

  if (orderId === '') {
    return <CreateOrder courseId={courseId} onCreated={(created) => void navigate(
      created.status === 'PENDING' ? `/checkout/${courseId}?orderId=${created.id}` : `/payments/result?orderId=${created.id}`,
    )} />
  }
  return (
    <QueryView query={order}>
      {(current) => current.status === 'PENDING' && <PayOrder order={current} onChangeCoupon={() => setParams({})} />}
    </QueryView>
  )
}
