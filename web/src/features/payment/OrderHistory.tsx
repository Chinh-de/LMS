import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { api } from '@/shared/api/http'
import { formatDateTime } from '@/shared/lib/format'
import { Pager, Panel } from '@/shared/ui/layout'
import { Empty, QueryView } from '@/shared/ui/states'
import { formatVnd, STATUS_LABEL } from './format'
import type { OrderPage } from './types'

const SIZE = 10
const cell = 'border-b border-border px-3 py-2'

export function OrderHistory() {
  const [page, setPage] = useState(0)
  const query = useQuery({
    queryKey: ['payment', 'orders', page],
    queryFn: () => api<OrderPage>(`/orders/mine?page=${page}&size=${SIZE}`),
  })
  return (
    <QueryView query={query} isEmpty={(data) => data.total === 0} empty={<Empty title="Bạn chưa có đơn hàng nào">Đơn xuất hiện ở đây sau khi bạn mua một khóa.</Empty>}>
      {(data) => (
        <Panel>
          <div className="overflow-x-auto">
            <table className="w-full min-w-xl text-left">
              <thead>
                <tr>
                  {['Khóa học', 'Ngày tạo', 'Phải trả', 'Trạng thái', ''].map((name) => (
                    <th key={name} className="border-b-2 border-border-strong px-3 py-2">{name}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {data.items.map((order) => (
                  <tr key={order.id}>
                    <th scope="row" className={`${cell} font-semibold`}>{order.courseTitle}</th>
                    <td className={cell}>{formatDateTime(order.createdAt)}</td>
                    <td className={cell}>{formatVnd(order.amountVnd)}</td>
                    <td className={cell}>{STATUS_LABEL[order.status]}</td>
                    <td className={cell}>
                      {order.status === 'PENDING' && (
                        <Link className="text-link underline" to={`/checkout/${order.courseId}?orderId=${order.id}`}>Thanh toán</Link>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pager page={page} size={SIZE} total={data.total} onPage={setPage} />
        </Panel>
      )}
    </QueryView>
  )
}
