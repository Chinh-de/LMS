import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import type { Permission, Role } from '@/shared/api/types'
import { ROLE_LABEL } from '@/shared/lib/access'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'

type SystemRoleRow = { role: Role; users: number; permissions: Permission[]; fixed: Permission[] }

const SYSTEM: [Permission, string, string][] = [
  ['USER_MANAGE', 'Quản lý người dùng', 'Tạo, khóa tài khoản, đổi vai trò, xem nhật ký và phân quyền'],
  ['CATEGORY_MANAGE', 'Quản lý danh mục', 'Thêm và xóa danh mục (lớp)'],
  ['PROMOTION_MANAGE', 'Quản lý mã giảm giá', 'Tạo và tắt mã giảm giá'],
  ['REVIEW_MODERATE', 'Kiểm duyệt đánh giá', 'Ẩn và hiện đánh giá khóa học'],
  ['COURSE_CREATE', 'Tạo khóa học', 'Tạo khóa và được gán làm giảng viên'],
  ['COURSE_ENROLL', 'Học khóa học', 'Đăng ký học và được gán làm trợ giảng'],
]
const cell = 'border-b border-border px-3 py-2 text-center'

export function Roles() {
  const client = useQueryClient()
  const system = useQuery({ queryKey: ['roles'], queryFn: () => api<SystemRoleRow[]>('/admin/roles') })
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
    </div>
  )
}
