import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Fragment } from 'react'
import { api } from '@/shared/api/http'
import type { CourseRole, Permission, Role } from '@/shared/api/types'
import { COURSE_ROLE_LABEL, ROLE_LABEL } from '@/shared/lib/access'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'

type SystemRoleRow = { role: Role; users: number; permissions: Permission[]; fixed: Permission[] }
type CourseRoleRow = { role: CourseRole; permissions: string[] }

const SYSTEM: [Permission, string, string][] = [
  ['USER_MANAGE', 'Quản lý người dùng', 'Tạo, khóa tài khoản, đổi vai trò, xem nhật ký và phân quyền'],
  ['CATEGORY_MANAGE', 'Quản lý danh mục', 'Thêm và xóa danh mục (lớp)'],
  ['COURSE_CREATE', 'Tạo khóa học', 'Tạo khóa và được gán làm giảng viên'],
  ['COURSE_ENROLL', 'Học khóa học', 'Đăng ký học và được gán làm trợ giảng'],
]
const COURSE: [string, string][] = [
  ['COURSE_MANAGE', 'Soạn nội dung, đề và cài đặt khóa'],
  ['SUBMISSION_GRADE', 'Chấm bài tập'],
  ['DISCUSSION_MODERATE', 'Trả lời và xóa nội dung hỏi đáp'],
  ['REPORT_VIEW', 'Xem báo cáo lớp'],
]

const cell = 'border-b border-border px-3 py-2 text-center'

export function Roles() {
  const client = useQueryClient()
  const system = useQuery({ queryKey: ['roles'], queryFn: () => api<SystemRoleRow[]>('/admin/roles') })
  const course = useQuery({ queryKey: ['course-roles'], queryFn: () => api<CourseRoleRow[]>('/course-roles') })
  const change = useMutation({
    mutationFn: (input: { role: Role; permission: Permission; granted: boolean }) =>
      api(`/admin/roles/${input.role}/permissions/${input.permission}`, { method: 'PUT', body: { granted: input.granted } }),
    onSuccess: () => Promise.all([client.invalidateQueries({ queryKey: ['roles'] }), client.invalidateQueries({ queryKey: ['me'] })]),
  })

  return (
    <div className="space-y-4">
      <Panel title="Vai trò hệ thống">
        <p className="mb-3 text-muted-foreground">Bấm ô để cấp hoặc thu quyền. Có hiệu lực ngay; người đang đăng nhập tải lại trang là thấy.</p>
        <ErrorNote error={change.error} />
        <QueryView query={system}>
          {(roles) => (
            <div className="overflow-x-auto">
              <table className="w-full min-w-xl text-left">
                <thead>
                  <tr>
                    <th className="border-b-2 border-border-strong py-2">Quyền</th>
                    {roles.map((r) => (
                      <th key={r.role} className="border-b-2 border-border-strong px-3 py-2 text-center">
                        {ROLE_LABEL[r.role]}
                        <span className="block text-sm font-normal text-muted-foreground">{r.users} tài khoản</span>
                      </th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {SYSTEM.map(([permission, name, detail]) => (
                    <tr key={permission}>
                      <th scope="row" className="border-b border-border py-2 pr-3">
                        {name}
                        <span className="block text-sm font-normal text-muted-foreground">{detail}</span>
                      </th>
                      {roles.map((r) => {
                        const granted = r.permissions.includes(permission)
                        const locked = r.fixed.includes(permission)
                        return (
                          <td key={r.role} className={cell}>
                            <label className="inline-flex size-11 items-center justify-center">
                              <input
                                type="checkbox"
                                className="size-6 accent-primary"
                                checked={granted}
                                disabled={locked || change.isPending}
                                aria-label={`${name} cho ${ROLE_LABEL[r.role]}`}
                                onChange={() => window.confirm(`${granted ? 'Thu' : 'Cấp'} quyền "${name}" của vai trò ${ROLE_LABEL[r.role]} (${r.users} tài khoản)?`) && change.mutate({ role: r.role, permission, granted: !granted })}
                              />
                            </label>
                            {locked && <span className="block text-xs text-muted-foreground">Cố định</span>}
                          </td>
                        )
                      })}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </QueryView>
      </Panel>
      <Panel title="Vai trò trong từng khóa">
        <p className="mb-3 text-muted-foreground">Cố định. Giảng viên khóa gán trợ giảng ở mục Cài đặt của khóa.</p>
        <QueryView query={course}>
          {(roles) => (
            <dl className="grid gap-3 sm:grid-cols-2">
              {roles.map((r) => (
                <Fragment key={r.role}>
                  <div className="rounded-md border border-border p-3">
                    <dt className="font-bold">{COURSE_ROLE_LABEL[r.role]}</dt>
                    <dd>
                      <ul className="mt-1 list-disc pl-5">
                        {COURSE.filter(([code]) => r.permissions.includes(code)).map(([code, name]) => <li key={code}>{name}</li>)}
                      </ul>
                    </dd>
                  </div>
                </Fragment>
              ))}
            </dl>
          )}
        </QueryView>
      </Panel>
    </div>
  )
}
