import { Accounts } from '@/features/admin'
import { PageHeader } from '@/shared/ui/layout'
import { useProfile } from './session'

export default function AdminUsersPage() {
  const { profile } = useProfile()
  return (
    <>
      <PageHeader title="Người dùng" description="Tạo tài khoản, gán vai trò, khóa tài khoản." />
      {profile && <Accounts selfId={profile.id} />}
    </>
  )
}
