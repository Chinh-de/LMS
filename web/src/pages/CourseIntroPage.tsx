import { Link, useParams } from 'react-router'
import { CoursePreview, EnrollButton, useEnrolledIds } from '@/features/catalog'
import { CourseAction, CoursePrice } from '@/features/payment'
import { CourseReviews } from '@/features/review'
import { can } from '@/shared/lib/access'
import { Button } from '@/shared/ui/button'
import { useProfile } from './session'

export default function CourseIntroPage() {
  const { courseId = '' } = useParams()
  const { token, profile } = useProfile()
  const student = can(profile, 'COURSE_ENROLL')
  const enrolled = useEnrolledIds(student)

  function action(requiresCode: boolean) {
    if (!token) {
      return (
        <div className="space-y-3">
          <Button asChild size="lg"><Link to={`/login?returnTo=${encodeURIComponent(`/courses/${courseId}`)}`}>Đăng nhập để đăng ký</Link></Button>
          <p>Chưa có tài khoản? <Link to="/register" className="text-link underline">Đăng ký học viên</Link></p>
        </div>
      )
    }
    if (!student) return <p>Chỉ tài khoản học viên đăng ký học được.</p>
    if (enrolled.has(courseId)) return <Button asChild size="lg"><Link to={`/learn/${courseId}`}>Vào học</Link></Button>
    return (
      <CourseAction courseId={courseId}>
        <EnrollButton courseId={courseId} requiresCode={requiresCode} />
      </CourseAction>
    )
  }

  return (
    <>
      <CoursePreview
        courseId={courseId}
        renderAction={(requiresCode) => (
          <div className="space-y-3">
            <CoursePrice courseId={courseId} />
            {action(requiresCode)}
          </div>
        )}
      />
      <CourseReviews courseId={courseId} />
    </>
  )
}
