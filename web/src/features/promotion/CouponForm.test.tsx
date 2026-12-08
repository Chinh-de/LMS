import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { CouponForm } from './CouponForm'

afterEach(cleanup)

const courses = [{ id: 'c1', title: 'Kiến trúc phần mềm' }]

function fill(label: string, value: string) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } })
}

test('gửi mã giảm theo số tiền cho một khóa, giờ đổi sang ISO', () => {
  const onSave = vi.fn()
  render(<CouponForm courses={courses} pending={false} error={null} onSave={onSave} />)

  fill('Mã', 'giam50k')
  fill('Loại giảm', 'AMOUNT')
  fill('Mức giảm (VND)', '50000')
  fill('Tổng lượt tối đa', '10')
  fill('Bắt đầu', '2026-12-01T08:00')
  fill('Kết thúc', '2027-01-01T08:00')
  fill('Áp dụng cho', 'c1')
  fireEvent.click(screen.getByRole('button', { name: 'Tạo mã' }))

  expect(onSave).toHaveBeenCalledWith(
    {
      code: 'giam50k',
      type: 'AMOUNT',
      value: 50000,
      startsAt: new Date('2026-12-01T08:00').toISOString(),
      endsAt: new Date('2027-01-01T08:00').toISOString(),
      maxUses: 10,
      courseId: 'c1',
    },
    expect.any(HTMLFormElement),
  )
})

test('lượt tối đa và khóa để trống thì gửi null', () => {
  const onSave = vi.fn()
  render(<CouponForm courses={courses} pending={false} error={null} onSave={onSave} />)

  fill('Mã', 'GIAM20')
  fill('Mức giảm (%)', '20')
  fill('Bắt đầu', '2026-12-01T08:00')
  fill('Kết thúc', '2027-01-01T08:00')
  fireEvent.click(screen.getByRole('button', { name: 'Tạo mã' }))

  expect(onSave).toHaveBeenCalledWith(
    expect.objectContaining({ code: 'GIAM20', type: 'PERCENT', value: 20, maxUses: null, courseId: null }),
    expect.any(HTMLFormElement),
  )
})
