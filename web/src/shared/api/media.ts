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
async function put(url: string, body: Blob, headers: Record<string, string>, onSent: (bytes: number) => void): Promise<void> {
  for (let attempt = 1; ; attempt++) {
    const status = await send(url, body, headers, onSent)
    if (status >= 200 && status < 300) return
    if (attempt === PART_ATTEMPTS) {
      throw new ApiError(status, 'upload_failed', 'Tải file lên không thành công.')
    }
    await new Promise((resolve) => setTimeout(resolve, attempt * 1000))
  }
}

/** Dùng XMLHttpRequest vì fetch không báo được số byte đã gửi. Lỗi mạng trả về 0. */
function send(url: string, body: Blob, headers: Record<string, string>, onSent: (bytes: number) => void) {
  return new Promise<number>((resolve) => {
    const request = new XMLHttpRequest()
    request.open('PUT', url)
    Object.entries(headers).forEach(([name, value]) => request.setRequestHeader(name, value))
    request.upload.onprogress = (event) => onSent(event.loaded)
    request.onload = () => resolve(request.status)
    request.onerror = () => resolve(0)
    request.send(body)
  })
}

/** Ba bước của một lần upload: xin URL, tải thẳng lên kho (file lớn chia phần), xác nhận. */
export async function uploadFile(
  courseId: string,
  file: File,
  onProgress: (percent: number) => void = () => {},
): Promise<{ assetId: string; status: AssetStatus }> {
  const ticket = await api<Ticket>(`/courses/${courseId}/media`, {
    method: 'POST',
    body: { fileName: file.name, contentType: file.type, size: file.size },
  })
  const report = (bytes: number) => onProgress(Math.min(100, Math.round((bytes * 100) / Math.max(file.size, 1))))
  if (ticket.uploadUrl) {
    await put(ticket.uploadUrl, file, { 'Content-Type': ticket.contentType }, report)
  } else {
    for (const [index, url] of ticket.partUrls.entries()) {
      const start = index * ticket.partSize
      await put(url, file.slice(start, start + ticket.partSize), {}, (sent) => report(start + sent))
    }
  }

  const { status } = await api<{ status: AssetStatus }>(`/media/${ticket.assetId}/complete`, { method: 'POST' })
  if (status === 'FAILED') throw new ApiError(422, 'invalid_file', 'File không đúng loại đã khai báo.')
  return { assetId: ticket.assetId, status }
}

/** Đường dẫn ký có hạn tới file trong kho. */
export async function assetUrl(assetId: string): Promise<string> {
  const { url } = await api<{ url: string }>(`/media/${assetId}/download`, { method: 'POST' })
  return url
}

export async function openAsset(assetId: string): Promise<void> {
  window.location.assign(await assetUrl(assetId))
}
