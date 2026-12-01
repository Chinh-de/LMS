import { api, ApiError } from './http'

export type AssetStatus = 'PENDING_UPLOAD' | 'PROCESSING' | 'READY' | 'FAILED'

type Ticket = {
  assetId: string
  uploadUrl: string | null
  contentType: string
  partSize: number
  partUrls: string[]
}

const PART_ATTEMPTS = 3

/** PUT thẳng lên kho; mạng chập chờn thì chỉ gửi lại phần đang lỗi. */
async function put(url: string, body: Blob, headers?: Record<string, string>): Promise<void> {
  for (let attempt = 1; ; attempt++) {
    const response = await fetch(url, { method: 'PUT', headers, body }).catch(() => null)
    if (response?.ok) return
    if (attempt === PART_ATTEMPTS) {
      throw new ApiError(response?.status ?? 0, 'upload_failed', 'Tải file lên không thành công.')
    }
    await new Promise((resolve) => setTimeout(resolve, attempt * 1000))
  }
}

/** Ba bước của một lần upload: xin URL, tải thẳng lên kho (file lớn chia phần), xác nhận. */
export async function uploadFile(courseId: string, file: File): Promise<{ assetId: string; status: AssetStatus }> {
  const ticket = await api<Ticket>(`/courses/${courseId}/media`, {
    method: 'POST',
    body: { fileName: file.name, contentType: file.type, size: file.size },
  })
  if (ticket.uploadUrl) {
    await put(ticket.uploadUrl, file, { 'Content-Type': ticket.contentType })
  } else {
    for (const [index, url] of ticket.partUrls.entries()) {
      await put(url, file.slice(index * ticket.partSize, (index + 1) * ticket.partSize))
    }
  }

  const { status } = await api<{ status: AssetStatus }>(`/media/${ticket.assetId}/complete`, { method: 'POST' })
  if (status === 'FAILED') throw new ApiError(422, 'invalid_file', 'File không đúng loại đã khai báo.')
  return { assetId: ticket.assetId, status }
}

export async function openAsset(assetId: string): Promise<void> {
  const { url } = await api<{ url: string }>(`/media/${assetId}/download`, { method: 'POST' })
  window.location.assign(url)
}
