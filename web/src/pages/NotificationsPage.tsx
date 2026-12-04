import { NotificationList } from '@/features/notifications'
import { PageHeader } from '@/shared/ui/layout'

export default function NotificationsPage() {
  return (
    <>
      <PageHeader title="Thông báo" />
      <NotificationList />
    </>
  )
}
