import { useQuery } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import type { Role } from '@/shared/api/types'
import { ROLE_LABEL } from '@/shared/lib/access'
import { ColumnChart, Donut, DonutTotal, monthPoints } from '@/shared/ui/charts'
import { BarList, Panel, Stats } from '@/shared/ui/layout'
import { QueryView } from '@/shared/ui/states'

type Overview = {
  usersByRole: Partial<Record<Role, number>>
  lockedUsers: number
  publishedCourses: number
  draftCourses: number
  enrollments: number
  topCourses?: { courseId: string; title: string; students: number }[]
  monthly?: { month: string; enrollments: number }[]
}

export function SystemOverview() {
  const overview = useQuery({ queryKey: ['admin-overview'], queryFn: () => api<Overview>('/admin/overview') })

  return (
    <QueryView query={overview}>
      {(data) => (
        <div className="space-y-4">
          <Stats items={[
            ['Khóa đã xuất bản', data.publishedCourses],
            ['Khóa nháp', data.draftCourses],
            ['Lượt đăng ký', data.enrollments],
            ['Tài khoản bị khóa', data.lockedUsers],
          ]} />
          <div className="grid gap-4 lg:grid-cols-2">
            <Panel title="Đăng ký mới 6 tháng gần nhất">
              <ColumnChart points={monthPoints(data.monthly ?? [])} unit="lượt đăng ký" />
              <p className="mt-3 text-sm text-muted-foreground">Chỉ tính những người đang còn học.</p>
            </Panel>
            <Panel title="Khóa đông học viên nhất">
              {data.topCourses?.length ? (
                <BarList items={data.topCourses.map((c) => ({ key: c.courseId, label: c.title, value: c.students }))} />
              ) : <p className="text-muted-foreground">Chưa có lượt đăng ký.</p>}
            </Panel>
            <Panel title="Tài khoản theo vai trò">
              <Donut
                parts={(Object.keys(ROLE_LABEL) as Role[]).map((role) => ({ key: role, label: ROLE_LABEL[role], value: data.usersByRole[role] ?? 0 }))}
                caption={<DonutTotal value={Object.values(data.usersByRole).reduce((s, n) => s + n, 0)} label="tài khoản" />}
              />
            </Panel>
            <Panel title="Khóa học theo trạng thái">
              <Donut
                parts={[{ key: 'published', label: 'Đã xuất bản', value: data.publishedCourses ?? 0 }, { key: 'draft', label: 'Nháp', value: data.draftCourses ?? 0 }]}
                caption={<DonutTotal value={(data.publishedCourses ?? 0) + (data.draftCourses ?? 0)} label="khóa" />}
              />
            </Panel>
          </div>
        </div>
      )}
    </QueryView>
  )
}
