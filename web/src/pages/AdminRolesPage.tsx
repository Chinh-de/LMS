import { Roles } from '@/features/admin'
import { PageHeader } from '@/shared/ui/layout'

export default function AdminRolesPage() {
  return (
    <>
      <PageHeader title="Phân quyền" description="Vai trò nào được làm việc gì." />
      <Roles />
    </>
  )
}
