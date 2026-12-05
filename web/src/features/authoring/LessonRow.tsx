import { ArrowDownIcon, ArrowUpIcon } from '@phosphor-icons/react'
import { useState } from 'react'
import type { CourseTree } from '@/shared/api/types'
import { fromLocalInput, toLocalInput } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { TextField } from '@/shared/ui/form'
import { ErrorNote } from '@/shared/ui/states'
import { AssetUpload } from './AssetUpload'
import { LessonForm } from './LessonForm'
import { useCourseChange } from './useCourseTree'

type Lesson = CourseTree['sections'][number]['lessons'][number]
type Props = {
  courseId: string
  lesson: Lesson
  onMove: (delta: number) => void
  isFirst: boolean
  isLast: boolean
}

const TYPE = { VIDEO: 'Video', ARTICLE: 'Bài đọc', DOCUMENT: 'Tài liệu', QUIZ: 'Kiểm tra' }

export function LessonRow({ courseId, lesson, onMove, isFirst, isLast }: Props) {
  // Mỗi bài một mutation riêng để lỗi và trạng thái "đã lưu" hiện ngay tại bài đó
  const change = useCourseChange(courseId)
  const [panel, setPanel] = useState<'edit' | 'settings' | null>(null)
  const [opensAt, setOpensAt] = useState(toLocalInput(lesson.availableFrom))
  const configure = (availableFrom: string | null, attachments: Lesson['attachments']) =>
    change.mutate({ path: `/lessons/${lesson.id}/settings`, method: 'PUT', body: { availableFrom, attachments } })

  return (
    <li className="py-2">
      <div className="flex flex-wrap items-center gap-2">
        <p className="min-w-0 flex-1 break-words">
          {lesson.title} <span className="text-sm text-muted-foreground">({TYPE[lesson.type]})</span>
        </p>
        <Button variant="ghost" size="icon" aria-label={`Đưa ${lesson.title} lên`} disabled={isFirst} onClick={() => onMove(-1)}><ArrowUpIcon aria-hidden /></Button>
        <Button variant="ghost" size="icon" aria-label={`Đưa ${lesson.title} xuống`} disabled={isLast} onClick={() => onMove(1)}><ArrowDownIcon aria-hidden /></Button>
        <Button variant="outline" size="sm" aria-expanded={panel === 'edit'} onClick={() => setPanel(panel === 'edit' ? null : 'edit')}>Sửa</Button>
        <Button variant="outline" size="sm" aria-expanded={panel === 'settings'} onClick={() => setPanel(panel === 'settings' ? null : 'settings')}>Lịch mở và tài liệu</Button>
        <Button variant="ghost" size="sm" aria-label={`Xóa ${lesson.title}`} onClick={() => window.confirm(`Xóa bài "${lesson.title}"?`) && change.mutate({ path: `/lessons/${lesson.id}`, method: 'DELETE' })}>Xóa</Button>
      </div>
      <ErrorNote error={change.error} />
      {change.isSuccess && panel === 'settings' && <p role="status" className="text-sm">Đã lưu.</p>}
      {panel === 'edit' && (
        <LessonForm
          courseId={courseId}
          initial={lesson}
          pending={change.isPending}
          onSave={({ title, data }) => change.mutate({ path: `/lessons/${lesson.id}`, method: 'PUT', body: { title, data } }, { onSuccess: () => setPanel(null) })}
        />
      )}
      {panel === 'settings' && (
        <div className="space-y-3 rounded-md border border-border bg-muted p-4">
          <div className="flex flex-wrap items-end gap-2">
            <TextField label="Chỉ mở từ thời điểm (để trống là mở ngay)" type="datetime-local" value={opensAt} onChange={(e) => setOpensAt(e.target.value)} />
            <Button type="button" variant="outline" size="sm" disabled={change.isPending}
              onClick={() => configure(fromLocalInput(opensAt), lesson.attachments)}>Lưu lịch mở</Button>
          </div>
          <ul className="space-y-1">
            {lesson.attachments.map((file) => (
              <li key={file.assetId} className="flex items-center gap-2">
                <span className="min-w-0 flex-1 break-words">{file.name}</span>
                <Button variant="ghost" size="sm" onClick={() => configure(lesson.availableFrom, lesson.attachments.filter((a) => a.assetId !== file.assetId))}>Gỡ</Button>
              </li>
            ))}
          </ul>
          <AssetUpload courseId={courseId} label="Thêm tài liệu đính kèm" accept="application/pdf,image/png,image/jpeg" assetId=""
            onUploaded={(assetId, name) => configure(lesson.availableFrom, [...lesson.attachments, { assetId, name }])} />
        </div>
      )}
    </li>
  )
}
