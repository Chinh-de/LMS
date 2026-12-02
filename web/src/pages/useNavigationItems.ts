import { useQuery } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import type { ManagedCourse, Page, Profile } from '@/shared/api/types'
import { can } from '@/shared/lib/access'

/** {@code group}: tên nhóm đứng trước mục đầu tiên, để việc học và việc trợ giảng không lẫn vào nhau. */
export type NavigationItem = { to: string; label: string; group?: string; end?: boolean }

/** Menu theo quyền. Mục trợ giảng chỉ hiện khi học viên thật sự được phân công. */
export function useNavigationItems(profile: Profile | undefined): NavigationItem[] {
  const student = can(profile, 'COURSE_ENROLL')
  const assisting = useQuery({
    queryKey: ['teaching', 'any', profile?.id],
    queryFn: () => api<Page<ManagedCourse>>('/courses/mine?page=0&size=1'),
    enabled: student,
  })
  const items: NavigationItem[] = []
  if (student) items.push({ to: '/my-courses', label: 'Khóa của tôi' }, { to: '/courses', label: 'Khám phá' }, { to: '/history', label: 'Lịch sử làm bài' })
  const teaches = can(profile, 'COURSE_CREATE')
  if (teaches || (student && (assisting.data?.total ?? 0) > 0)) {
    items.push(
      { to: '/teach', label: teaches ? 'Khóa tôi dạy' : 'Khóa hỗ trợ', group: teaches ? undefined : 'Trợ giảng', end: true },
      { to: '/teach/grading', label: 'Chấm bài' },
      { to: '/teach/questions', label: 'Hỏi đáp' },
    )
  }
  if (can(profile, 'USER_MANAGE')) items.push({ to: '/admin/overview', label: 'Tổng quan' }, { to: '/admin/users', label: 'Người dùng' })
  if (can(profile, 'CATEGORY_MANAGE')) items.push({ to: '/admin/categories', label: 'Danh mục' })
  if (can(profile, 'USER_MANAGE')) items.push({ to: '/admin/audit-log', label: 'Nhật ký' })
  return items
}
