import { api, ApiError } from './http'

export type AssetStatus = 'PENDING_UPLOAD' | 'PROCESSING' | 'READY' | 'FAILED'

type Ticket = { assetId: string; uploadUrl: string; contentType: string }

/** Ba bước của một lần upload: xin URL, tải thẳng lên kho, xác nhận để server kiểm tra file. */
export async function uploadFile(courseId: string, file: File): Promise<{ assetId: string; status: AssetStatus }> {
  const ticket = await api<Ticket>(`/courses/${courseId}/media`, {
    method: 'POST',
    body: { fileName: file.name, contentType: file.type, size: file.size },
  })
  const stored = await fetch(ticket.uploadUrl, {
    method: 'PUT',
    headers: { 'Content-Type': ticket.contentType },
    body: file,
  }).catch(() => null)
  if (!stored?.ok) throw new ApiError(stored?.status ?? 0, 'upload_failed', 'Tải file lên không thành công.')

  const { status } = await api<{ status: AssetStatus }>(`/media/${ticket.assetId}/complete`, { method: 'POST' })
  if (status === 'FAILED') throw new ApiError(422, 'invalid_file', 'File không đúng loại đã khai báo.')
  return { assetId: ticket.assetId, status }
}

export async function openAsset(assetId: string): Promise<void> {
  const { url } = await api<{ url: string }>(`/media/${assetId}/download`, { method: 'POST' })
  window.location.assign(url)
}
