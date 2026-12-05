import { useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router'
import { api, ApiError } from '@/shared/api/http'
import { field, formatDateTime } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, TextField } from '@/shared/ui/form'
import { PageHeader, Panel } from '@/shared/ui/layout'
import { ErrorNote, Skeleton } from '@/shared/ui/states'

type Verification = { studentName: string; courseTitle: string; completedAt: string }

/** Trang công khai: nhập mã in trên chứng chỉ để biết chứng chỉ là thật. */
export default function CertificatePage() {
  const [params, setParams] = useSearchParams()
  const code = params.get('code')?.trim() ?? ''
  const result = useQuery({
    queryKey: ['certificate', code],
    queryFn: () => api<Verification>(`/certificates/${encodeURIComponent(code)}`),
    enabled: code !== '',
    retry: false,
  })
  const notFound = result.error instanceof ApiError && (result.error.status === 404 || result.error.status === 400)

  return (
    <>
      <PageHeader title="Kiểm tra chứng chỉ" description="Nhập mã in ở cuối chứng chỉ." />
      <Panel>
        <form className="flex flex-wrap items-end gap-3" onSubmit={onSubmit((data) => setParams({ code: field(data, 'code') }))}>
          <div className="min-w-72 flex-1"><TextField key={code} label="Mã chứng chỉ" name="code" defaultValue={code} required /></div>
          <Button type="submit">Kiểm tra</Button>
        </form>
      </Panel>
      <div className="mt-4">
        {result.isFetching && <Skeleton lines={1} />}
        {notFound && <p role="alert" className="font-bold">Không có chứng chỉ nào với mã này.</p>}
        {!notFound && <ErrorNote error={result.error} />}
        {result.data && (
          <Panel title="Chứng chỉ hợp lệ">
            <p><strong>{result.data.studentName}</strong> đã hoàn thành khóa <strong>{result.data.courseTitle}</strong></p>
            <p className="text-muted-foreground">ngày {formatDateTime(result.data.completedAt)}.</p>
          </Panel>
        )}
      </div>
    </>
  )
}
