import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import { Button } from './button'

afterEach(cleanup)

test('nút chính theo kiểu clay và đủ vùng chạm', () => {
  render(<Button>Lưu</Button>)

  const button = screen.getByRole('button', { name: 'Lưu' })
  expect(button.className).toContain('shadow-clay')
  expect(button.className).toContain('h-11')
})

test('className truyền vào ghi đè class cùng nhóm', () => {
  render(<Button className="h-12">Gửi</Button>)

  const { className } = screen.getByRole('button', { name: 'Gửi' })
  expect(className).toContain('h-12')
  expect(className).not.toContain('h-11')
})
