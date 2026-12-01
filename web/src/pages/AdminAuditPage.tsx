import { AuditTrail } from '@/features/admin'
import { PageHeader } from '@/shared/ui/layout'

export default function AdminAuditPage() {
  return (
    <>
      <PageHeader title="Nhật ký thao tác" description="Thay đổi về tài khoản và danh mục. Thao tác mới có thể hiện trễ vài giây." />
      <AuditTrail />
    </>
  )
}
