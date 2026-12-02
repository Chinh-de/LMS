import type { ReactNode } from 'react'

/** Bảng màu phân loại đã kiểm bằng validate_palette (nền sáng); luôn đi kèm chú giải có số. */
export const SERIES = ['#2a78d6', '#1baf7a', '#eda100']

export type Point = { key: string; label: string; value: number }

/**
 * Biểu đồ cột một chuỗi số liệu. Giá trị ghi bằng chữ trên đầu cột nên không phụ thuộc vào rê chuột
 * hay màu; trình đọc màn hình đọc theo danh sách.
 */
export function ColumnChart({ points, unit, max }: { points: Point[]; unit: string; max?: number }) {
  const top = max ?? Math.max(1, ...points.map((p) => p.value))
  return (
    <ul className="flex h-52 items-stretch">
      {points.map((point) => (
        <li key={point.key} title={`${point.label}: ${point.value} ${unit}`} className="group flex min-w-0 flex-1 flex-col items-center justify-end px-1">
          <span className="text-sm font-bold">{point.value}</span>
          <span
            aria-hidden
            className="w-full max-w-12 rounded-t-[4px] group-hover:brightness-110"
            style={{ height: `${(point.value / top) * 70}%`, background: SERIES[0] }}
          />
          <span className="-mx-1 h-10 w-[calc(100%+0.5rem)] border-t-2 border-border-strong px-1 pt-1 text-center text-xs leading-tight break-words">{point.label}</span>
          <span className="sr-only">{unit}</span>
        </li>
      ))}
    </ul>
  )
}

/** Tỉ trọng của tối đa ba phần trong một tổng. */
export function Donut({ parts, caption }: { parts: Point[]; caption: ReactNode }) {
  const total = parts.reduce((sum, part) => sum + part.value, 0)
  const radius = 42
  const around = 2 * Math.PI * radius
  const gap = parts.filter((p) => p.value > 0).length > 1 ? 2 : 0
  let start = 0
  return (
    <figure className="flex flex-wrap items-center gap-5">
      <div className="relative size-40 shrink-0">
        <svg viewBox="0 0 100 100" aria-hidden className="size-full -rotate-90">
          <circle cx="50" cy="50" r={radius} fill="none" strokeWidth="13" className="stroke-border" />
          {total > 0 && parts.map((part, index) => {
            const length = (part.value / total) * around
            const offset = start
            start += length
            if (part.value === 0) return null
            return (
              <circle key={part.key} cx="50" cy="50" r={radius} fill="none" strokeWidth="13" stroke={SERIES[index]}
                strokeDasharray={`${Math.max(0, length - gap)} ${around}`} strokeDashoffset={-offset}>
                <title>{`${part.label}: ${part.value}`}</title>
              </circle>
            )
          })}
        </svg>
        <figcaption className="absolute inset-0 grid place-content-center text-center">{caption}</figcaption>
      </div>
      <ul className="space-y-1">
        {parts.map((part, index) => (
          <li key={part.key} className="flex items-center gap-2">
            <span aria-hidden className="size-4 rounded-sm" style={{ background: SERIES[index] }} />
            <span>{part.label}</span>
            <strong>{part.value}</strong>
            {total > 0 && <span className="text-muted-foreground">({Math.round((part.value / total) * 100)}%)</span>}
          </li>
        ))}
      </ul>
    </figure>
  )
}

export function DonutTotal({ value, label }: { value: ReactNode; label: string }) {
  return (
    <>
      <span className="font-heading text-2xl font-bold">{value}</span>
      <span className="text-xs text-muted-foreground">{label}</span>
    </>
  )
}

export const monthPoints = (months: { month: string; enrollments: number }[]): Point[] =>
  months.map((m) => ({ key: m.month, label: `T${Number(m.month.slice(5))}/${m.month.slice(2, 4)}`, value: m.enrollments }))
