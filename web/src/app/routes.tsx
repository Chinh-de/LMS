import type { RouteObject } from 'react-router'
import { AppShell } from './AppShell'

// Mỗi trang là một gói riêng, chỉ tải khi mở tới
const page = (load: () => Promise<{ default: React.ComponentType }>) => async () => ({ Component: (await load()).default })

export const routes: RouteObject[] = [
  { path: '/', lazy: page(() => import('@/pages/LandingPage')) },
  { path: '/login', lazy: page(() => import('@/pages/LoginPage')) },
  {
    element: <AppShell />,
    children: [
      { path: '/courses', lazy: page(() => import('@/pages/CoursesPage')) },
      { path: '/learn/:courseId', lazy: page(() => import('@/pages/LearnPage')) },
      { path: '/notifications', lazy: page(() => import('@/pages/NotificationsPage')) },
      { path: '/teach', lazy: page(() => import('@/pages/TeachPage')) },
      { path: '/teach/:courseId', lazy: page(() => import('@/pages/TeachCoursePage')) },
      { path: '/admin', lazy: page(() => import('@/pages/AdminPage')) },
    ],
  },
  { path: '*', lazy: page(() => import('@/pages/NotFoundPage')) },
]
