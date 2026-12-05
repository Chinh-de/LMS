import { Star } from '@phosphor-icons/react'
import { useQuery } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import type { CourseReviewsPage } from './types'

/** Hiển thị điểm sao trung bình trên thẻ khóa học ở danh mục. */
export function CourseRating({ courseId }: { courseId: string }) {
  const query = useQuery({
    queryKey: ['course-rating', courseId],
    queryFn: () => api<CourseReviewsPage>(`/courses/${courseId}/reviews?size=1`),
  })

  if (!query.data || query.data.count === 0) return null

  return (
    <p className="inline-flex items-center gap-1 text-sm font-bold">
      <Star weight="fill" className="size-4 text-primary" aria-hidden />
      <span>{query.data.average.toFixed(1)}</span>
      <span className="font-normal text-muted-foreground">({query.data.count})</span>
    </p>
  )
}
