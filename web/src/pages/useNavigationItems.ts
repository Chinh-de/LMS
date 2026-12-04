import { useQuery } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import type { ManagedCourse, Page, Profile } from '@/shared/api/types'
import { can } from '@/shared/lib/access'

export type NavigationItem = { to: string; label: string }

/** Menu theo quyền. Mục trợ giảng chỉ hiện khi học viên thật sự được phân công. */
export function useNavigationItems(profile: Profile | undefined): NavigationItem[] {
  const student = can(profile, 'COURSE_ENROLL')
  const assisting = useQuery({
    queryKey: ['teaching', 'any', profile?.id],
    queryFn: () => api<Page<ManagedCourse>>('/courses/mine?page=0&size=1'),
    enabled: student,
  })
  const items: NavigationItem[] = []
  if (student) items.push({ to: '/my-courses', label: 'Khóa của tôi' }, { to: '/courses', label: 'Khám phá' }, { to: '/history', label: 'Lịch sử làm bài' }, { to: '/orders', label: 'Đơn hàng' })
  if (can(profile, 'COURSE_CREATE')) {
    items.push({ to: '/teach', label: 'Khóa tôi dạy' }, { to: '/teach/grading', label: 'Chấm bài' }, { to: '/teach/questions', label: 'Hỏi đáp' })
  } else if (student && (assisting.data?.total ?? 0) > 0) {
    // Gộp một mục để menu vừa một hàng; các việc con nằm trong trang
    items.push({ to: '/teach', label: 'Trợ giảng' })
  }
  if (can(profile, 'USER_MANAGE')) items.push({ to: '/admin/overview', label: 'Tổng quan' }, { to: '/admin/users', label: 'Người dùng' }, { to: '/admin/roles', label: 'Phân quyền' })
  if (can(profile, 'CATEGORY_MANAGE')) items.push({ to: '/admin/categories', label: 'Danh mục' })
  if (can(profile, 'PROMOTION_MANAGE')) items.push({ to: '/admin/coupons', label: 'Mã giảm giá' })
  if (can(profile, 'REVIEW_MODERATE')) items.push({ to: '/admin/reviews', label: 'Đánh giá' })
  if (can(profile, 'USER_MANAGE')) items.push({ to: '/admin/audit-log', label: 'Nhật ký' })
  return items
}
