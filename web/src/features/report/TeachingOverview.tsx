import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { api } from '@/shared/api/http'
import { BarList, Panel, Stats } from '@/shared/ui/layout'
import { QueryView } from '@/shared/ui/states'

type Overview = {
  courseCount: number
  publishedCount: number
  studentCount: number
  enrollmentCount: number
  topCourses: { courseId: string; title: string; students: number }[]
  monthly: { month: string; enrollments: number }[]
}

const monthLabel = (value: string) => `Tháng ${value.slice(5)}/${value.slice(0, 4)}`

export function TeachingOverview() {
  const overview = useQuery({ queryKey: ['teaching-overview'], queryFn: () => api<Overview>('/teaching/overview') })

  return (
    <QueryView query={overview} isEmpty={(d) => d.courseCount === 0} empty={null}>
      {(data) => (
        <div className="space-y-4">
          <Stats items={[
            ['Số khóa', data.courseCount],
            ['Đã xuất bản', data.publishedCount],
            ['Học viên', data.studentCount],
            ['Lượt đăng ký', data.enrollmentCount],
          ]} />
          <div className="grid gap-4 lg:grid-cols-2">
            <Panel title="Khóa đông học viên nhất">
              <BarList items={data.topCourses.map((course) => ({
                key: course.courseId,
                label: <Link to={`/teach/${course.courseId}`} className="text-link underline">{course.title}</Link>,
                value: course.students,
              }))} />
            </Panel>
            <Panel title="Đăng ký mới theo tháng">
              <BarList items={data.monthly.map((month) => ({ key: month.month, label: monthLabel(month.month), value: month.enrollments }))} />
              <p className="mt-3 text-sm text-muted-foreground">Chỉ tính những người đang còn học.</p>
            </Panel>
          </div>
        </div>
      )}
    </QueryView>
  )
}
