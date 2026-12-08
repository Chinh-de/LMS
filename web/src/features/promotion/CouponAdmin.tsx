import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Page } from '@/shared/api/types'
import { formatDateTime } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Pager, Panel } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'
import { CouponForm } from './CouponForm'
import type { Coupon, CouponDraft, CourseOption } from './types'

const vnd = new Intl.NumberFormat('vi-VN')

const discountLabel = (coupon: Coupon) =>
  coupon.type === 'PERCENT' ? `Giảm ${coupon.value}%` : `Giảm ${vnd.format(coupon.value)} VND`

export function CouponAdmin() {
  const client = useQueryClient()
  const [page, setPage] = useState(0)
  const refresh = () => client.invalidateQueries({ queryKey: ['coupons'] })
  const coupons = useQuery({
    queryKey: ['coupons', page],
    queryFn: () => api<Page<Coupon>>(`/coupons?page=${page}&size=20`),
    placeholderData: keepPreviousData,
  })
  // Mã chỉ áp dụng được cho khóa đã xuất bản, nên chọn trong danh mục công khai
  const courses = useQuery({
    queryKey: ['coupon-courses'],
    queryFn: () => api<Page<CourseOption>>('/courses?size=100'),
  })
  const titles = new Map(courses.data?.items.map((course) => [course.id, course.title]))
  const create = useMutation({
    mutationFn: ({ draft }: { draft: CouponDraft; form: HTMLFormElement }) =>
      api<Coupon>('/coupons', { method: 'POST', body: draft }),
    onSuccess: (_result, input) => {
      input.form.reset()
      return refresh()
    },
  })
  const disable = useMutation({
    mutationFn: (id: string) => api<Coupon>(`/coupons/${id}/disable`, { method: 'POST' }),
    onSuccess: refresh,
  })

  return (
    <div className="space-y-4">
      <Panel title="Tạo mã giảm giá">
        <CouponForm
          courses={courses.data?.items ?? []}
          pending={create.isPending}
          error={create.error}
          onSave={(draft, form) => create.mutate({ draft, form })}
        />
        {create.isSuccess && <p role="status" className="mt-2">Đã tạo mã {create.data.code}.</p>}
      </Panel>
      <Panel title="Danh sách mã">
        <ErrorNote error={disable.error} />
        <QueryView query={coupons} isEmpty={(data) => data.total === 0} empty={<p className="text-muted-foreground">Chưa có mã nào.</p>}>
          {(data) => (
            <>
              <ul className="divide-y divide-border">
                {data.items.map((coupon) => (
                  <li key={coupon.id} className="flex flex-wrap items-center gap-2 py-2">
                    <div className="min-w-0 flex-1 break-words">
                      <p>
                        <strong>{coupon.code}</strong>, {discountLabel(coupon)}
                        {coupon.active ? <span className="text-link">, đang bật</span> : <strong className="text-destructive">, đã tắt</strong>}
                      </p>
                      <p className="text-sm text-muted-foreground">
                        {formatDateTime(coupon.startsAt)} đến {formatDateTime(coupon.endsAt)}.{' '}
                        Đã dùng {coupon.used}{coupon.maxUses === null ? ' lượt, không giới hạn' : `/${coupon.maxUses} lượt`}.{' '}
                        {coupon.courseId === null ? 'Mọi khóa.' : `Khóa: ${titles.get(coupon.courseId) ?? coupon.courseId}.`}
                      </p>
                    </div>
                    {coupon.active && (
                      <Button
                        variant="outline"
                        size="sm"
                        disabled={disable.isPending}
                        onClick={() => {
                          if (window.confirm(`Tắt mã ${coupon.code}? Mã đã tắt không bật lại được.`)) disable.mutate(coupon.id)
                        }}
                      >
                        Tắt mã
                      </Button>
                    )}
                  </li>
                ))}
              </ul>
              <Pager page={data.page} size={data.size} total={data.total} onPage={setPage} />
            </>
          )}
        </QueryView>
      </Panel>
    </div>
  )
}
