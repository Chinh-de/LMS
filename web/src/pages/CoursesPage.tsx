import { CourseCatalog } from '@/features/catalog'
import { CourseRating } from '@/features/review'
import { can } from '@/shared/lib/access'
import { PageHeader } from '@/shared/ui/layout'
import { useProfile } from './session'

export default function CoursesPage() {
  const { profile } = useProfile()
  return (
    <>
      <PageHeader title="Khám phá khóa học" description="Các khóa đã xuất bản. Khóa có mã lớp sẽ hỏi mã khi đăng ký." />
      <CourseCatalog isStudent={can(profile, 'COURSE_ENROLL')} renderRating={(courseId) => <CourseRating courseId={courseId} />} />
    </>
  )
}
