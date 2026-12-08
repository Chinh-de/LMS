export type OrderStatus = 'PENDING' | 'PAID' | 'FAILED' | 'EXPIRED'

export type Order = {
  id: string
  courseId: string
  courseTitle: string
  priceVnd: number
  discountVnd: number
  amountVnd: number
  couponCode: string | null
  status: OrderStatus
  createdAt: string
}

/** POST /orders */
export type CreatedOrder = { order: Order; checkoutUrl: string }

export type Price = { amountVnd: number }

export type OrderPage = { items: Order[]; page: number; size: number; total: number }
