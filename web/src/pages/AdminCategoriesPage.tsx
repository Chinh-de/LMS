import { Categories } from '@/features/admin'
import { PageHeader } from '@/shared/ui/layout'

export default function AdminCategoriesPage() {
  return (
    <>
      <PageHeader title="Danh mục" description="Nhóm khóa học để học viên lọc khi tìm khóa." />
      <Categories />
    </>
  )
}
