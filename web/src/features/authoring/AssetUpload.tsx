import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useRef, useState } from 'react'
import { api } from '@/shared/api/http'
import { assetUrl, uploadFile, type AssetStatus } from '@/shared/api/media'
import { Button } from '@/shared/ui/button'
import { FilePreview } from '@/shared/ui/file-preview'
import { Field } from '@/shared/ui/form'
import { ProgressBar } from '@/shared/ui/layout'
import { ErrorNote } from '@/shared/ui/states'

type Props = {
  courseId: string
  label: string
  accept: string
  assetId: string
  onUploaded: (assetId: string, fileName: string) => void
  /** Báo cho form cha để khóa nút lưu khi file chưa tải xong. */
  onUploadingChange?: (uploading: boolean) => void
}

type Asset = { status: AssetStatus; fileName: string; contentType: string }

/** Ngắn hơn hạn 5 phút của link tải ở backend (IssuePlaybackUseCase.DOWNLOAD_TTL). */
const LINK_REFRESH_MS = 4 * 60 * 1000

const STATUS = { PENDING_UPLOAD: 'Chờ tải lên', PROCESSING: 'Đang chuyển mã video', READY: 'File đã sẵn sàng', FAILED: 'Xử lý thất bại' }

/** Chọn file là xem trước và tải lên ngay; video hiện trạng thái chuyển mã cho đến khi sẵn sàng. */
export function AssetUpload({ courseId, label, accept, assetId, onUploaded, onUploadingChange }: Props) {
  const client = useQueryClient()
  const [picked, setPicked] = useState<File>()
  const [percent, setPercent] = useState(0)
  // Đổi key để chọn lại đúng file vừa lỗi vẫn kích hoạt onChange
  const [inputKey, setInputKey] = useState(0)
  // Ô tải bị gỡ giữa chừng (đổi loại bài) thì file tải xong sau đó không được gắn vào nội dung mới
  const mounted = useRef(true)
  useEffect(() => {
    mounted.current = true
    return () => {
      mounted.current = false
    }
  }, [])
  const upload = useMutation({
    mutationFn: async (file: File) => ({ ...(await uploadFile(courseId, file, setPercent)), name: file.name }),
    onSuccess: (result) => {
      if (mounted.current) onUploaded(result.assetId, result.name)
    },
    onSettled: () => setInputKey((key) => key + 1),
  })
  const asset = useQuery({
    queryKey: ['asset', assetId],
    queryFn: () => api<Asset>(`/media/${assetId}`),
    enabled: !!assetId,
    refetchInterval: (query) => (query.state.data?.status === 'PROCESSING' ? 3000 : false),
  })
  const savedImage = !picked && asset.data?.status === 'READY' && asset.data.contentType.startsWith('image/')
  const link = useQuery({
    queryKey: ['asset-url', assetId],
    queryFn: () => assetUrl(assetId),
    enabled: savedImage,
    // Link tải chỉ có hạn 5 phút: lấy link mới trước khi hết hạn, và khi ảnh không tải được
    staleTime: LINK_REFRESH_MS,
    refetchInterval: LINK_REFRESH_MS,
  })
  const retry = useMutation({
    mutationFn: () => api(`/media/${assetId}/retry`, { method: 'POST' }),
    onSuccess: () => client.invalidateQueries({ queryKey: ['asset', assetId] }),
  })

  useEffect(() => {
    onUploadingChange?.(upload.isPending)
    // Ô tải bị gỡ giữa chừng (đổi sang YouTube) thì form cha không còn chờ nữa
    return () => onUploadingChange?.(false)
  }, [upload.isPending, onUploadingChange])

  function choose(file: File) {
    setPicked(file)
    setPercent(0)
    upload.mutate(file)
  }

  return (
    <div className="space-y-2">
      <Field label={label}>
        {(id) => (
          <input key={inputKey} id={id} type="file" accept={accept} className="block min-h-11 w-full" disabled={upload.isPending}
            onChange={(e) => e.target.files?.[0] && choose(e.target.files[0])} />
        )}
      </Field>
      <FilePreview key={assetId} file={picked} url={link.data} contentType={asset.data?.contentType} alt={label} onBroken={() => void link.refetch()} />
      {upload.isPending ? (
        <ProgressBar percent={percent} label="Đang tải lên" />
      ) : (
        asset.data && <p role="status" className="text-sm">{`${asset.data.fileName}: ${STATUS[asset.data.status]}`}</p>
      )}
      {asset.data?.status === 'FAILED' && (
        <Button type="button" variant="outline" size="sm" onClick={() => retry.mutate()}>Thử xử lý lại</Button>
      )}
      <ErrorNote error={upload.error ?? retry.error} />
    </div>
  )
}
