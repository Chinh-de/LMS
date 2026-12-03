import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import { App } from './App'

afterEach(cleanup)

test('hiện trang tạm khi đang làm lại', async () => {
  render(<App />)
  expect((await screen.findByRole('heading')).textContent).toBe('LMS đang được làm lại')
})
