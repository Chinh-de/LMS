import { useEffect, useRef, useState } from 'react'

type Props = {
  /** File vừa chọn trên máy, xem được ngay trước khi tải lên xong. */
  file?: File
  /** Đường dẫn của file đã lưu trong kho. */
  url?: string
  contentType?: string
  alt: string
  /** Ảnh đã lưu không tải được, thường vì link hết hạn. */
  onBroken?: () => void
}

/** Xem trước ảnh, video; loại khác hiện tên và dung lượng. */
export function FilePreview({ file, url, contentType, alt, onBroken }: Props) {
  const localUrl = useObjectUrl(file)
  // Chỉ xin link mới một lần: file hỏng hẳn thì link mới (địa chỉ khác) cũng lỗi, không được lặp mãi.
  // Bên gọi đổi key khi đổi file để đặt lại.
  const reported = useRef(false)
  const broken = () => {
    if (reported.current) return
    reported.current = true
    onBroken?.()
  }
  const source = localUrl ?? url
  const type = file?.type ?? contentType ?? ''

  if (source && type.startsWith('image/')) {
    return <img src={source} alt={alt} onError={broken} className="aspect-video w-full max-w-md rounded-md border border-border object-cover" />
  }
  if (localUrl && type.startsWith('video/')) {
    // Chỉ xem trước file trên máy; video đã lưu cần chuyển mã nên phát ở trang học
    return <video src={localUrl} controls aria-label={alt} className="aspect-video w-full max-w-md rounded-md border border-border" />
  }
  // File đã lưu thì tên đã có ở dòng trạng thái
  if (!file) return null
  return <p className="text-sm">{`${file.name}, ${formatSize(file.size)}`}</p>
}

/** Đường dẫn tạm tới file trên máy, thu hồi khi đổi file để không rò bộ nhớ. */
function useObjectUrl(file?: File) {
  const [url, setUrl] = useState<string>()
  useEffect(() => {
    if (!file) return
    const created = URL.createObjectURL(file)
    // Tạo và thu hồi trong cùng effect để đúng cả khi StrictMode chạy effect hai lần
    // eslint-disable-next-line react-hooks/set-state-in-effect
    setUrl(created)
    return () => {
      URL.revokeObjectURL(created)
      setUrl(undefined)
    }
  }, [file])
  return url
}

function formatSize(bytes: number) {
  if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}
