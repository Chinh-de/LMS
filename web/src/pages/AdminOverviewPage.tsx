import { SystemOverview } from '@/features/admin'
import { PageHeader } from '@/shared/ui/layout'

export default function AdminOverviewPage() {
  return (
    <>
      <PageHeader title="Tổng quan hệ thống" description="Số liệu tại thời điểm xem." />
      <SystemOverview />
    </>
  )
}
