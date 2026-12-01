import type { CourseRole, Permission, Profile, Role } from '@/shared/api/types'

// Web chỉ ẩn hiện theo quyền server trả về; server vẫn là nơi chặn thật
export const can = (profile: Profile | undefined, permission: Permission) =>
  profile?.permissions.includes(permission) ?? false

/** Trang đầu sau khi đăng nhập, theo việc chính của từng người. */
export function homeFor(profile: Profile): string {
  if (can(profile, 'USER_MANAGE')) return '/admin/overview'
  if (can(profile, 'COURSE_CREATE')) return '/teach'
  return '/my-courses'
}

export const ROLE_LABEL: Record<Role, string> = { ADMIN: 'Quản trị', INSTRUCTOR: 'Giảng viên', STUDENT: 'Học viên' }
export const COURSE_ROLE_LABEL: Record<CourseRole, string> = { INSTRUCTOR: 'Giảng viên', ASSISTANT: 'Trợ giảng' }
