import { AdminPanel } from '@/features/admin'
import { useProfile } from '@/features/auth'
import { Empty } from '@/shared/ui/states'
import { PageHeader } from '@/shared/ui/layout'

export default function AdminPage() {
  const { profile } = useProfile()
  // Server vẫn kiểm tra quyền; chặn ở đây để không nháy màn hình quản trị
  if (profile?.role !== 'ADMIN') return <Empty title="403: Bạn không có quyền vào trang này" />
  return (
    <>
      <PageHeader title="Quản trị" />
      <AdminPanel selfId={profile.id} />
    </>
  )
}
