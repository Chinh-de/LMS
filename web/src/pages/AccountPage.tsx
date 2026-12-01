import { AccountSettings, useProfile } from '@/features/auth'
import { PageHeader } from '@/shared/ui/layout'

export default function AccountPage() {
  const { profile } = useProfile()
  return (
    <>
      <PageHeader title="Tài khoản của tôi" />
      {profile && <AccountSettings profile={profile} />}
    </>
  )
}
