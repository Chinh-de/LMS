import type { RouteObject } from 'react-router'
import { AppShell } from './AppShell'
import { PublicShell } from './PublicShell'
import { RequirePermission } from './RequirePermission'

// Mỗi trang là một gói riêng, chỉ tải khi mở tới
const page = (load: () => Promise<{ default: React.ComponentType }>) => async () => ({ Component: (await load()).default })

export const routes: RouteObject[] = [
  { path: '/', lazy: page(() => import('@/pages/LandingPage')) },
  { path: '/login', lazy: page(() => import('@/pages/LoginPage')) },
  { path: '/register', lazy: page(() => import('@/pages/RegisterPage')) },
  {
    element: <PublicShell />,
    children: [
      { path: '/courses', lazy: page(() => import('@/pages/CoursesPage')) },
      { path: '/courses/:courseId', lazy: page(() => import('@/pages/CourseIntroPage')) },
    ],
  },
  {
    element: <AppShell />,
    children: [
      { path: '/home', lazy: page(() => import('@/pages/HomePage')) },
      { path: '/account', lazy: page(() => import('@/pages/AccountPage')) },
      { path: '/notifications', lazy: page(() => import('@/pages/NotificationsPage')) },
      {
        element: <RequirePermission anyOf={['COURSE_ENROLL']} />,
        children: [
          { path: '/my-courses', lazy: page(() => import('@/pages/MyCoursesPage')) },
          { path: '/history', lazy: page(() => import('@/pages/QuizHistoryPage')) },
          { path: '/learn/:courseId', lazy: page(() => import('@/pages/LearnPage')) },
        ],
      },
      {
        // Học viên vào được vì có thể được phân công làm trợ giảng
        element: <RequirePermission anyOf={['COURSE_CREATE', 'COURSE_ENROLL']} />,
        children: [
          { path: '/teach', lazy: page(() => import('@/pages/TeachPage')) },
          { path: '/teach/grading', lazy: page(() => import('@/pages/GradingPage')) },
          { path: '/teach/questions', lazy: page(() => import('@/pages/QuestionsPage')) },
          { path: '/teach/:courseId', lazy: page(() => import('@/pages/TeachCoursePage')) },
        ],
      },
      {
        element: <RequirePermission anyOf={['USER_MANAGE']} />,
        children: [
          { path: '/admin/overview', lazy: page(() => import('@/pages/AdminOverviewPage')) },
          { path: '/admin/roles', lazy: page(() => import('@/pages/AdminRolesPage')) },
          { path: '/admin/users', lazy: page(() => import('@/pages/AdminUsersPage')) },
          { path: '/admin/audit-log', lazy: page(() => import('@/pages/AdminAuditPage')) },
        ],
      },
      {
        element: <RequirePermission anyOf={['CATEGORY_MANAGE']} />,
        children: [{ path: '/admin/categories', lazy: page(() => import('@/pages/AdminCategoriesPage')) }],
      },
    ],
  },
  { path: '*', lazy: page(() => import('@/pages/NotFoundPage')) },
]
