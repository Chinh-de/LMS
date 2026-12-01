import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import { uploadFile, type AssetStatus } from '@/shared/api/media'
import { Button } from '@/shared/ui/button'
import { Field } from '@/shared/ui/form'
import { ErrorNote } from '@/shared/ui/states'

type Props = {
  courseId: string
  label: string
  accept: string
  assetId: string
  onUploaded: (assetId: string, fileName: string) => void
}

const STATUS = { PENDING_UPLOAD: 'Chờ tải lên', PROCESSING: 'Đang chuyển mã video', READY: 'File đã sẵn sàng', FAILED: 'Xử lý thất bại' }

/** Chọn file là tải lên ngay; video hiện trạng thái chuyển mã cho đến khi sẵn sàng. */
export function AssetUpload({ courseId, label, accept, assetId, onUploaded }: Props) {
  const client = useQueryClient()
  const upload = useMutation({
    mutationFn: async (file: File) => ({ ...(await uploadFile(courseId, file)), name: file.name }),
    onSuccess: (result) => onUploaded(result.assetId, result.name),
  })
  const status = useQuery({
    queryKey: ['asset', assetId],
    queryFn: () => api<{ status: AssetStatus; fileName: string }>(`/media/${assetId}`),
    enabled: !!assetId,
    refetchInterval: (query) => (query.state.data?.status === 'PROCESSING' ? 3000 : false),
  })
  const retry = useMutation({
    mutationFn: () => api(`/media/${assetId}/retry`, { method: 'POST' }),
    onSuccess: () => client.invalidateQueries({ queryKey: ['asset', assetId] }),
  })

  return (
    <div className="space-y-2">
      <Field label={label}>
        {(id) => (
          <input id={id} type="file" accept={accept} className="block min-h-11 w-full" disabled={upload.isPending}
            onChange={(e) => e.target.files?.[0] && upload.mutate(e.target.files[0])} />
        )}
      </Field>
      <p role="status" className="text-sm">
        {upload.isPending ? 'Đang tải lên' : status.data && `${status.data.fileName}: ${STATUS[status.data.status]}`}
      </p>
      {status.data?.status === 'FAILED' && (
        <Button type="button" variant="outline" size="sm" onClick={() => retry.mutate()}>Thử xử lý lại</Button>
      )}
      <ErrorNote error={upload.error ?? retry.error} />
    </div>
  )
}
