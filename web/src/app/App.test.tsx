import { render, screen } from '@testing-library/react'
import { expect, test } from 'vitest'
import { App } from './App'

test('hiển thị tên nền tảng', () => {
  render(<App />)
  expect(screen.getByRole('heading', { level: 1, name: 'Nền tảng học trực tuyến' })).toBeTruthy()
})
