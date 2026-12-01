import { Navigate, NavLink, Outlet, useLocation } from 'react-router'
import { useProfile } from '@/pages/session'
import { UnreadBadge } from '@/pages/UnreadBadge'
import { session } from '@/shared/lib/session'
import { Button } from '@/shared/ui/button'
import { QueryView } from '@/shared/ui/states'

const linkClass = 'inline-flex min-h-11 items-center rounded-md px-3 font-bold hover:bg-accent aria-[current=page]:bg-secondary'

/** Khung cho các trang cần đăng nhập. Chưa đăng nhập thì sang /login và nhớ trang đang mở. */
export function AppShell() {
  const location = useLocation()
  const { token, query } = useProfile()
  if (!token) {
    return <Navigate to={`/login?returnTo=${encodeURIComponent(location.pathname + location.search)}`} replace />
  }
  return (
    <>
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:bg-background focus:p-2">Tới nội dung chính</a>
      <header className="border-b-2 border-border-strong">
        <nav aria-label="Chính" className="mx-auto flex max-w-7xl flex-wrap items-center gap-1 px-4 py-2">
          <NavLink to="/" className="mr-3 inline-flex min-h-11 items-center font-heading text-xl font-bold">LMS</NavLink>
          <NavLink to="/courses" className={linkClass}>Khóa học</NavLink>
          <NavLink to="/teach" className={linkClass}>Giảng dạy</NavLink>
          <NavLink to="/notifications" className={linkClass}>
            Thông báo
            <UnreadBadge />
          </NavLink>
          {query.data?.role === 'ADMIN' && <NavLink to="/admin" className={linkClass}>Quản trị</NavLink>}
          <span className="ml-auto flex items-center gap-2">
            <span className="hidden text-sm sm:inline">{query.data?.displayName}</span>
            <Button variant="outline" size="sm" onClick={() => session.clear()}>Đăng xuất</Button>
          </span>
        </nav>
      </header>
      <main id="main" className="mx-auto max-w-7xl px-4 py-6">
        <QueryView query={query}>{() => <Outlet />}</QueryView>
      </main>
    </>
  )
}
