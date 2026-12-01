import type { ReactNode } from 'react'
import { Button } from './button'

export function PageHeader({ title, description, actions }: { title: string; description?: ReactNode; actions?: ReactNode }) {
  return (
    <header className="banner mb-6 flex flex-wrap items-center justify-between gap-3 px-5 py-4">
      <div>
        <h1 className="text-3xl font-bold">{title}</h1>
        {description && <p className="mt-1 text-foreground">{description}</p>}
      </div>
      {actions && <div className="flex flex-wrap gap-2">{actions}</div>}
    </header>
  )
}

export function Panel({ title, actions, children }: { title?: string; actions?: ReactNode; children: ReactNode }) {
  return (
    <section className="surface p-4 sm:p-5">
      {(title || actions) && (
        <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
          {title && <h2 className="text-xl font-semibold">{title}</h2>}
          {actions}
        </div>
      )}
      {children}
    </section>
  )
}

export function Stats({ items }: { items: [label: string, value: ReactNode][] }) {
  return (
    <dl className="grid grid-cols-2 gap-3 lg:grid-cols-4">
      {items.map(([label, value]) => (
        <div key={label} className="surface p-4">
          <dt className="text-muted-foreground">{label}</dt>
          <dd className="font-heading text-3xl font-bold">{value}</dd>
        </div>
      ))}
    </dl>
  )
}

/** Thanh ngang so sánh vài giá trị; số luôn hiện bằng chữ, thanh chỉ để nhìn nhanh. */
export function BarList({ items }: { items: { key: string; label: ReactNode; value: number }[] }) {
  const most = Math.max(1, ...items.map((item) => item.value))
  return (
    <ul className="space-y-2">
      {items.map((item) => (
        <li key={item.key} className="grid grid-cols-[minmax(0,12rem)_1fr_3rem] items-center gap-2">
          <span className="break-words">{item.label}</span>
          <span aria-hidden className="h-5 rounded-sm bg-foreground" style={{ width: `${(item.value / most) * 100}%` }} />
          <span className="text-right font-bold">{item.value}</span>
        </li>
      ))}
    </ul>
  )
}

export function Pager({ page, size, total, onPage }: { page: number; size: number; total: number; onPage: (page: number) => void }) {
  const pages = Math.max(1, Math.ceil(total / size))
  if (pages === 1) return null
  return (
    <nav aria-label="Phân trang" className="surface mt-5 ml-auto flex w-fit items-center gap-3 px-3 py-2">
      <Button variant="outline" size="sm" disabled={page === 0} onClick={() => onPage(page - 1)}>
        Trang trước
      </Button>
      <span className="text-sm">
        {page + 1} / {pages}
      </span>
      <Button variant="outline" size="sm" disabled={page + 1 >= pages} onClick={() => onPage(page + 1)}>
        Trang sau
      </Button>
    </nav>
  )
}

export function ProgressBar({ percent, label }: { percent: number; label: string }) {
  return (
    <div className="flex items-center gap-3">
      <div
        role="progressbar"
        aria-label={label}
        aria-valuenow={percent}
        aria-valuemin={0}
        aria-valuemax={100}
        className="h-3 flex-1 overflow-hidden rounded-full border border-border-strong bg-background"
      >
        <div className="h-full bg-primary" style={{ width: `${percent}%` }} />
      </div>
      <span className="w-11 text-right text-sm font-bold">{percent}%</span>
    </div>
  )
}
