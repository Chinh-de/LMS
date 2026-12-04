import { Link, Outlet } from 'react-router'
import { useProfile } from '@/pages/session'
import type { Permission } from '@/shared/api/types'
import { can } from '@/shared/lib/access'
import { Empty } from '@/shared/ui/states'

/** Chặn cả khi gõ thẳng địa chỉ. AppShell đã tải xong hồ sơ trước khi tới đây. */
export function RequirePermission({ anyOf }: { anyOf: Permission[] }) {
  const { query } = useProfile()
  if (anyOf.some((permission) => can(query.data, permission))) return <Outlet />
  return (
    <Empty title="403: Tài khoản của bạn không dùng được trang này">
      <Link to="/home" className="text-link underline">Về trang của tôi</Link>
    </Empty>
  )
}
