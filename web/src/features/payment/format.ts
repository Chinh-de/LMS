import type { OrderStatus } from './types'

const number = new Intl.NumberFormat('vi-VN')

/** 199000 thành "199.000 ₫"; 0 là miễn phí. */
export const formatVnd = (amountVnd: number) => (amountVnd === 0 ? 'Miễn phí' : `${number.format(amountVnd)} ₫`)

export const STATUS_LABEL: Record<OrderStatus, string> = {
  PENDING: 'Chờ thanh toán',
  PAID: 'Đã thanh toán',
  FAILED: 'Thất bại',
  EXPIRED: 'Hết hạn',
}
