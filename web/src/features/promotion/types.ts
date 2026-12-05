// Khớp CouponController (backend/.../presentation/rest/promotion)

export type DiscountType = 'PERCENT' | 'AMOUNT'

export type CouponDraft = {
  code: string
  type: DiscountType
  value: number
  startsAt: string
  endsAt: string
  maxUses: number | null
  courseId: string | null
}

export type Coupon = CouponDraft & { id: string; active: boolean; used: number }

export type CourseOption = { id: string; title: string }
