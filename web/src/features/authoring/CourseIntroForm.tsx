import { Link } from 'react-router'
import type { CourseTree } from '@/shared/api/types'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Textarea, TextField } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { AssetUpload } from './AssetUpload'
import type { useCourseChange } from './useCourseTree'

export function CourseIntroForm({ course, change }: { course: CourseTree; change: ReturnType<typeof useCourseChange> }) {
  return (
    <Panel
      title="Trang giới thiệu"
      actions={course.status === 'PUBLISHED' && <Button asChild variant="outline" size="sm"><Link to={`/courses/${course.id}`}>Xem như học viên thấy</Link></Button>}
    >
      <form
        className="space-y-3"
        onSubmit={onSubmit((data) => change.mutate({ path: '/intro', method: 'PUT', body: { summary: field(data, 'summary'), description: field(data, 'description') } }))}
      >
        <TextField label="Mô tả ngắn" name="summary" maxLength={300} defaultValue={course.summary} hint="Hiện trên thẻ khóa học, tối đa 300 ký tự." />
        <Field label="Giới thiệu đầy đủ (Markdown)">
          {(id) => <Textarea id={id} name="description" maxLength={5000} defaultValue={course.description} />}
        </Field>
        <Button type="submit" disabled={change.isPending}>Lưu giới thiệu</Button>
      </form>
      <div className="mt-5 border-t border-border pt-4">
        <AssetUpload
          courseId={course.id}
          label="Ảnh bìa (PNG hoặc JPEG, tỷ lệ 16:9)"
          accept="image/png,image/jpeg"
          assetId={course.coverAssetId ?? ''}
          onUploaded={(assetId) => change.mutate({ path: '/cover', method: 'PUT', body: { assetId } })}
        />
        {course.coverAssetId && (
          <Button variant="ghost" size="sm" onClick={() => change.mutate({ path: '/cover', method: 'PUT', body: { assetId: null } })}>Bỏ ảnh bìa</Button>
        )}
      </div>
    </Panel>
  )
}
