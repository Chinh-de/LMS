import type { Page } from '@/shared/api/types'

export type ReviewItem = {
  id: string
  courseId: string
  authorName: string
  rating: number
  comment: string | null
  updatedAt: string
}

export type CourseReviewsPage = {
  average: number
  count: number
  reviews: Page<ReviewItem>
}

export type ModerationReviewItem = {
  id: string
  courseId: string
  courseTitle: string
  authorName: string
  rating: number
  comment: string | null
  hidden: boolean
  updatedAt: string
}
