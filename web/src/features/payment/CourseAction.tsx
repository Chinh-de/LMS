import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { Button } from '@/shared/ui/button'
import { Skeleton } from '@/shared/ui/states'
import { formatVnd } from './format'
import { usePrice } from './queries'

/**
 * Chỗ cắm ở trang giới thiệu khóa: khóa trả phí thì thay nút đăng ký bằng nút mua.
 * Trang giới thiệu chỉ gọi component này khi người xem chưa đăng ký; khi không tải được giá, vẫn hiện nút đăng ký
 * vì server từ chối đăng ký khóa trả phí chưa mua.
 */
export function CourseAction({ courseId, children }: { courseId: string; children: ReactNode }) {
  const price = usePrice(courseId)
  if (price.isPending) return <Skeleton lines={1} />
  const amount = price.data?.amountVnd ?? 0
  if (amount === 0) return children
  return (
    <div className="space-y-2">
      <p className="text-muted-foreground">Khóa này trả phí, cần mua trước khi học.</p>
      <Button asChild size="lg">
        <Link to={`/checkout/${courseId}`}>Mua khóa ({formatVnd(amount)})</Link>
      </Button>
    </div>
  )
}
