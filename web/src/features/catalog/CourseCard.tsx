import type { ReactNode } from 'react'
import { Link } from 'react-router'
import type { CourseCardData } from '@/shared/api/types'
import { Card, CardContent } from '@/shared/ui/card'

/** Ảnh bìa, hoặc dải sọc kèm chữ cái đầu khi khóa chưa có ảnh. */
export function CourseCover({ url, title, className = '' }: { url: string | null; title: string; className?: string }) {
  return url ? (
    <img src={url} alt="" loading="lazy" className={`aspect-video w-full border-b-[3px] border-border-strong object-cover ${className}`} />
  ) : (
    <div aria-hidden className={`stripes grid aspect-video w-full place-items-center border-b-[3px] border-border-strong ${className}`}>
      <span className="rounded-lg border-2 border-border-strong bg-background px-4 py-1 font-heading text-3xl font-bold shadow-soft">
        {title.trim().charAt(0).toUpperCase()}
      </span>
    </div>
  )
}

export function CourseCard({ course, action, rating }: { course: CourseCardData; action?: ReactNode; rating?: ReactNode }) {
  return (
    <Card variant="clay" className="h-full overflow-hidden pt-0 pb-5">
      <CourseCover url={course.coverUrl} title={course.title} />
      <CardContent className="flex h-full flex-col gap-2 px-5">
        <p className="flex flex-wrap gap-2 text-sm font-bold empty:hidden">
          {course.categoryName && <span className="rounded-md border-2 border-border-strong bg-tint-peach px-2">{course.categoryName}</span>}
          {course.subject && <span className="rounded-md border-2 border-border-strong bg-secondary px-2">{course.subject}</span>}
        </p>
        <h3 className="text-lg font-semibold break-words">
          <Link to={`/courses/${course.id}`} className="inline-block py-1 hover:underline">{course.title}</Link>
        </h3>
        {rating}
        {course.summary && <p className="line-clamp-3 text-muted-foreground">{course.summary}</p>}
        {action && <div className="mt-auto pt-2">{action}</div>}
      </CardContent>
    </Card>
  )
}
