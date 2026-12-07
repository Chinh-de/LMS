import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'
import { usePrice } from './queries'
import type { Price } from './types'

const MIN_PRICE = 10000
const RULE = 'Giá phải bằng 0 (miễn phí) hoặc từ 10.000 đồng.'

/** Tab Cài đặt khi soạn khóa: người quản lý khóa đặt giá. 0 là miễn phí, giá khác 0 phải từ 10.000. */
export function CoursePriceSetting({ courseId }: { courseId: string }) {
  const client = useQueryClient()
  const price = usePrice(courseId)
  const [invalid, setInvalid] = useState(false)
  const save = useMutation({
    mutationFn: (amountVnd: number) => api<Price>(`/courses/${courseId}/price`, { method: 'PUT', body: { amountVnd } }),
    onSuccess: (saved) => client.setQueryData(['payment', 'price', courseId], saved),
  })

  function submit(data: FormData) {
    const raw = String(data.get('amountVnd') ?? '').trim()
    const amount = Number(raw)
    const valid = raw !== '' && Number.isInteger(amount) && (amount === 0 || amount >= MIN_PRICE)
    setInvalid(!valid)
    if (valid) save.mutate(amount)
  }

  return (
    <Panel title="Giá khóa">
      <QueryView query={price}>
        {(current) => (
          <form className="max-w-sm space-y-3" onSubmit={onSubmit(submit)}>
            <TextField
              key={current.amountVnd}
              label="Giá khóa (VND)"
              name="amountVnd"
              type="number"
              inputMode="numeric"
              defaultValue={current.amountVnd}
              hint="Nhập 0 để miễn phí. Giá khác 0 phải từ 10.000 đồng."
            />
            {invalid && <p role="alert" className="text-sm text-destructive">{RULE}</p>}
            <ErrorNote error={save.error} />
            {save.isSuccess && !invalid && <p role="status">Đã lưu giá khóa.</p>}
            <Button type="submit" disabled={save.isPending}>Lưu giá</Button>
          </form>
        )}
      </QueryView>
    </Panel>
  )
}
