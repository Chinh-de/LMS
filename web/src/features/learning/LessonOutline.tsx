import { CheckCircleIcon, CircleIcon, LockIcon } from '@phosphor-icons/react'
import { Link } from 'react-router'
import type { LearningLesson } from '@/shared/api/types'
import { formatDateTime } from '@/shared/lib/format'

const TYPE_LABEL = { VIDEO: 'Video', ARTICLE: 'Bài đọc', DOCUMENT: 'Tài liệu', QUIZ: 'Kiểm tra' }

function lockText(lesson: LearningLesson) {
  return lesson.lockReason === 'NOT_YET_OPEN' && lesson.availableFrom
    ? `Mở lúc ${formatDateTime(lesson.availableFrom)}`
    : 'Hoàn thành bài trước để mở'
}

export function LessonOutline({ lessons, currentId }: { lessons: LearningLesson[]; currentId?: string }) {
  const sections = new Map<string, LearningLesson[]>()
  lessons.forEach((lesson) => sections.set(lesson.sectionId, [...(sections.get(lesson.sectionId) ?? []), lesson]))

  return (
    <nav aria-label="Mục lục khóa học" className="space-y-4">
      {[...sections.entries()].map(([sectionId, items]) => (
        <div key={sectionId}>
          <h2 className="mb-1 text-base font-semibold">{items[0].sectionTitle}</h2>
          <ul>
            {items.map((lesson) => {
              const Icon = lesson.completed ? CheckCircleIcon : lesson.lockReason ? LockIcon : CircleIcon
              const status = lesson.completed ? 'Đã xong' : lesson.lockReason ? lockText(lesson) : TYPE_LABEL[lesson.type]
              const content = (
                <>
                  <Icon aria-hidden size={20} weight={lesson.completed ? 'fill' : 'regular'} className={lesson.completed ? 'mt-0.5 shrink-0 text-link' : 'mt-0.5 shrink-0'} />
                  <span className="min-w-0">
                    <span className="block break-words">{lesson.title}</span>
                    <span className="block text-sm text-muted-foreground">{status}</span>
                  </span>
                </>
              )
              const classes = 'flex min-h-11 gap-2 rounded-md px-2 py-2'
              return (
                <li key={lesson.lessonId}>
                  {lesson.lockReason ? (
                    <div className={`${classes} text-muted-foreground`}>{content}</div>
                  ) : (
                    <Link
                      to={`?lesson=${lesson.lessonId}`}
                      aria-current={lesson.lessonId === currentId ? 'page' : undefined}
                      className={`${classes} hover:bg-accent aria-[current=page]:bg-secondary aria-[current=page]:font-bold`}
                    >
                      {content}
                    </Link>
                  )}
                </li>
              )
            })}
          </ul>
        </div>
      ))}
    </nav>
  )
}
