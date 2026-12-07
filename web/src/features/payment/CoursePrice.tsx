import { formatVnd } from './format'
import { usePrice } from './queries'

/** Giá khóa ở trang giới thiệu; cả khách cũng thấy. */
export function CoursePrice({ courseId }: { courseId: string }) {
  const price = usePrice(courseId)
  if (price.isPending) return null
  if (price.isError) return <p className="text-muted-foreground">Không tải được giá khóa.</p>
  return <p className="font-heading text-2xl font-bold">{formatVnd(price.data.amountVnd)}</p>
}
