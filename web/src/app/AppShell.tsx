import { Fragment } from 'react'
import { Navigate, NavLink, Outlet, useLocation, useNavigate } from 'react-router'
import { useProfile } from '@/pages/session'
import { UnreadBadge } from '@/pages/UnreadBadge'
import { useNavigationItems } from '@/pages/useNavigationItems'
import { can, ROLE_LABEL } from '@/shared/lib/access'
import { session } from '@/shared/lib/session'
import { Button } from '@/shared/ui/button'
import { QueryView } from '@/shared/ui/states'

const linkClass =
  'inline-flex min-h-11 items-center rounded-md border-2 border-transparent px-3 font-bold hover:bg-accent aria-[current=page]:border-border-strong aria-[current=page]:bg-secondary aria-[current=page]:shadow-soft'

/** Khung cho các trang cần đăng nhập. Chưa đăng nhập thì sang /login và nhớ trang đang mở. */
export function AppShell() {
  const location = useLocation()
  const navigate = useNavigate()
  const { token, query } = useProfile()
  const items = useNavigationItems(query.data)
  // Thông báo chỉ phát sinh cho người học và người dạy
  const getsNotices = can(query.data, 'COURSE_ENROLL') || can(query.data, 'COURSE_CREATE')

  // Rời trang trước rồi mới xóa phiên, để người đăng nhập sau không bị đưa về trang của người trước
  async function signOut() {
    await navigate('/')
    session.clear()
  }
  if (!token) {
    return <Navigate to={`/login?returnTo=${encodeURIComponent(location.pathname + location.search)}`} replace />
  }
  return (
    <>
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:bg-background focus:p-2">Tới nội dung chính</a>
      <header className="border-b-[3px] border-border-strong bg-background">
        <nav aria-label="Chính" className="mx-auto flex max-w-7xl flex-wrap items-center gap-1 px-4 py-2">
          <NavLink to="/" className="mr-3 inline-flex min-h-11 items-center rounded-lg border-2 border-border-strong bg-primary px-3 font-heading text-xl font-bold shadow-soft">LMS</NavLink>
          {items.map((item, index) => {
            // Từ mục mở nhóm trở đi xuống một hàng riêng bên dưới
            const grouped = items.slice(0, index + 1).some((i) => i.group)
            return (
              <Fragment key={item.to}>
                {item.group && (
                  <>
                    <span aria-hidden className="order-1 basis-full border-t-2 border-border" />
                    <span className="order-1 pr-2 pl-1 text-sm font-bold text-muted-foreground">{item.group}</span>
                  </>
                )}
                <NavLink to={item.to} end={item.end} className={grouped ? `${linkClass} order-1` : linkClass}>{item.label}</NavLink>
              </Fragment>
            )
          })}
          {getsNotices && (
            <NavLink to="/notifications" className={linkClass}>
              Thông báo
              <UnreadBadge />
            </NavLink>
          )}
          <span className="ml-auto flex items-center gap-2">
            <NavLink to="/account" className={linkClass}>
              <span className="sr-only">Tài khoản của </span>
              <span className="max-w-40 truncate text-sm">{query.data?.displayName}</span>
              {query.data && <span className="ml-2 rounded-md border-2 border-border-strong bg-tint-peach px-1.5 text-sm font-bold">{ROLE_LABEL[query.data.role]}</span>}
            </NavLink>
            <Button variant="outline" size="sm" onClick={() => void signOut()}>Đăng xuất</Button>
          </span>
        </nav>
        <div aria-hidden className="stripes h-2 border-t-2 border-border-strong" />
      </header>
      <main id="main" className="mx-auto max-w-7xl px-4 py-6">
        <QueryView query={query}>{() => <Outlet />}</QueryView>
      </main>
    </>
  )
}
