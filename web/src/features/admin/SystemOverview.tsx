import { useQuery } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import type { Role } from '@/shared/api/types'
import { ROLE_LABEL } from '@/shared/lib/access'
import { BarList, Panel, Stats } from '@/shared/ui/layout'
import { QueryView } from '@/shared/ui/states'

type Overview = {
  usersByRole: Partial<Record<Role, number>>
  lockedUsers: number
  publishedCourses: number
  draftCourses: number
  enrollments: number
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
          <Panel title="Tài khoản theo vai trò">
            <BarList items={(Object.keys(ROLE_LABEL) as Role[]).map((role) => ({ key: role, label: ROLE_LABEL[role], value: data.usersByRole[role] ?? 0 }))} />
          </Panel>
        </div>
      )}
    </QueryView>
  )
}
