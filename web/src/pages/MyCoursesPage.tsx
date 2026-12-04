import { Link } from 'react-router'
import { MyCourses } from '@/features/catalog'
import { Button } from '@/shared/ui/button'
import { PageHeader } from '@/shared/ui/layout'

export default function MyCoursesPage() {
  return (
    <>
      <PageHeader
        title="Khóa của tôi"
        description="Học tiếp từ chỗ đang dở, tải chứng chỉ khi hoàn thành."
        actions={<Button asChild variant="outline"><Link to="/courses">Tìm khóa mới</Link></Button>}
      />
      <MyCourses />
    </>
  )
}
