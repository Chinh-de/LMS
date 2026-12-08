import { useQuery, type Query } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import type { Order, Price } from './types'

/** Giá khóa; khách cũng gọi được. */
export const usePrice = (courseId: string) =>
  useQuery({ queryKey: ['payment', 'price', courseId], queryFn: () => api<Price>(`/courses/${courseId}/price`) })

/** {@code poll} nhận đơn mới nhất và số lần đã tải; trả số mili giây chờ lần hỏi tiếp, hoặc false để dừng. */
export const useOrder = (orderId: string, poll?: (order: Order | undefined, updates: number) => number | false) =>
  useQuery<Order>({
    queryKey: ['payment', 'order', orderId],
    queryFn: () => api<Order>(`/orders/${orderId}`),
    enabled: orderId !== '',
    refetchInterval: poll && ((query: Query<Order>) => poll(query.state.data, query.state.dataUpdateCount)),
  })
