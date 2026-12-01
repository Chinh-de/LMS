import { Link } from 'react-router'
import { Button } from '@/shared/ui/button'

export function PublicHeader() {
  return (
    <header className="border-b-[3px] border-border-strong bg-background">
      <nav aria-label="Chính" className="mx-auto flex max-w-7xl flex-wrap items-center gap-2 px-4 py-2">
        <Link to="/" className="mr-auto inline-flex min-h-11 items-center rounded-lg border-2 border-border-strong bg-primary px-3 font-heading text-xl font-bold shadow-soft">LMS</Link>
        <Button asChild variant="ghost"><Link to="/courses">Khóa học</Link></Button>
        <Button asChild variant="ghost"><Link to="/register">Đăng ký</Link></Button>
        <Button asChild variant="outline"><Link to="/login">Đăng nhập</Link></Button>
      </nav>
      <div aria-hidden className="stripes h-2 border-t-2 border-border-strong" />
    </header>
  )
}
