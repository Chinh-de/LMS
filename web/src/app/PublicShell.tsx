import { Outlet } from 'react-router'
import { PublicHeader } from '@/pages/PublicHeader'
import { useProfile } from '@/pages/session'
import { AppShell } from './AppShell'

/** Trang khách xem được: người đã đăng nhập thấy khung quen thuộc, khách thấy thanh đăng nhập. */
export function PublicShell() {
  const { token } = useProfile()
  if (token) return <AppShell />
  return (
    <>
      <PublicHeader />
      <main className="mx-auto max-w-7xl px-4 py-6"><Outlet /></main>
    </>
  )
}
