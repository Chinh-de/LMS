import { CourseCatalog } from '@/features/catalog'
import { PageHeader } from '@/shared/ui/layout'

export default function CoursesPage() {
  return (
    <>
      <PageHeader title="Khám phá khóa học" description="Các khóa đã xuất bản. Khóa có mã lớp sẽ hỏi mã khi đăng ký." />
      <CourseCatalog />
    </>
  )
}
