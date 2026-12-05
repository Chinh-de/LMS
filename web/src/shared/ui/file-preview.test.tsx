import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { FilePreview } from './file-preview'

beforeEach(() => {
  // jsdom không có URL.createObjectURL
  URL.createObjectURL = vi.fn(() => 'blob:xem-truoc')
  URL.revokeObjectURL = vi.fn()
})
afterEach(cleanup)

test('ảnh vừa chọn hiện ngay, trước khi tải lên xong', () => {
  render(<FilePreview file={new File(['x'], 'bia.png', { type: 'image/png' })} alt="Ảnh bìa" />)

  expect(screen.getByRole('img', { name: 'Ảnh bìa' }).getAttribute('src')).toBe('blob:xem-truoc')
})

test('ảnh đã lưu hiện theo đường dẫn từ kho', () => {
  render(<FilePreview url="https://kho/bia.png" contentType="image/jpeg" alt="Ảnh bìa" />)

  expect(screen.getByRole('img', { name: 'Ảnh bìa' }).getAttribute('src')).toBe('https://kho/bia.png')
})

test('ảnh đã lưu lỗi tải thì xin link mới', () => {
  const onBroken = vi.fn()
  const { rerender } = render(<FilePreview url="https://kho/het-han.png" contentType="image/png" alt="Ảnh bìa" onBroken={onBroken} />)

  fireEvent.error(screen.getByRole('img', { name: 'Ảnh bìa' }))
  // File hỏng hẳn thì link mới (địa chỉ khác) cũng lỗi: không xin lại lần nữa
  rerender(<FilePreview url="https://kho/link-moi.png" contentType="image/png" alt="Ảnh bìa" onBroken={onBroken} />)
  fireEvent.error(screen.getByRole('img', { name: 'Ảnh bìa' }))

  expect(onBroken).toHaveBeenCalledTimes(1)
})

test('video vừa chọn phát được từ file cục bộ', () => {
  const { container } = render(<FilePreview file={new File(['x'], 'bai1.mp4', { type: 'video/mp4' })} alt="Video" />)

  expect(container.querySelector('video')?.getAttribute('src')).toBe('blob:xem-truoc')
})

test('tài liệu hiện tên và dung lượng', () => {
  render(<FilePreview file={new File(['x'.repeat(2048)], 'de-cuong.pdf', { type: 'application/pdf' })} alt="Tài liệu" />)

  expect(screen.getByText('de-cuong.pdf, 2 KB')).toBeTruthy()
})

test('thu hồi đường dẫn tạm khi bỏ file', () => {
  const { unmount } = render(<FilePreview file={new File(['x'], 'bia.png', { type: 'image/png' })} alt="Ảnh bìa" />)

  unmount()

  expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:xem-truoc')
})
