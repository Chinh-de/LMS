import type { ReactNode } from 'react'

/** Chỗ cắm ở trang giới thiệu khóa: khóa trả phí chưa mua thì payment thay nút đăng ký bằng giá và nút mua. */
export function CourseAction({ children }: { courseId: string; children: ReactNode }) {
  return children
}
