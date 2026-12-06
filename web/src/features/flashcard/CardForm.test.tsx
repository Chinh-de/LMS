import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { CardForm } from './CardForm'

afterEach(cleanup)

test('gửi hai mặt đã cắt khoảng trắng', () => {
  const onSave = vi.fn()
  render(<CardForm submitLabel="Thêm thẻ" pending={false} error={null} onSave={onSave} />)

  fireEvent.change(screen.getByLabelText('Mặt trước'), { target: { value: '  apple ' } })
  fireEvent.change(screen.getByLabelText('Mặt sau'), { target: { value: ' quả táo ' } })
  fireEvent.click(screen.getByRole('button', { name: 'Thêm thẻ' }))

  expect(onSave).toHaveBeenCalledWith({ front: 'apple', back: 'quả táo' }, expect.any(HTMLFormElement))
})

test('điền sẵn thẻ đang sửa và giới hạn độ dài theo đặc tả', () => {
  render(
    <CardForm
      card={{ front: 'cat', back: 'con mèo' }}
      submitLabel="Lưu thẻ"
      pending={false}
      error={null}
      onSave={() => {}}
    />,
  )

  const front = screen.getByLabelText('Mặt trước') as HTMLTextAreaElement
  const back = screen.getByLabelText('Mặt sau') as HTMLTextAreaElement
  expect(front.value).toBe('cat')
  expect(back.value).toBe('con mèo')
  expect(front.maxLength).toBe(500)
  expect(back.maxLength).toBe(2000)
})
