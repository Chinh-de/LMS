import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { LessonType } from '@/shared/api/types'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Select, Textarea, TextField } from '@/shared/ui/form'
import { Markdown } from '@/shared/ui/markdown'
import { AssetUpload } from './AssetUpload'

export type LessonDraft = { title: string; type: LessonType; data: Record<string, string> }

type Props = {
  courseId: string
  initial?: LessonDraft
  pending: boolean
  onSave: (draft: LessonDraft) => void
}

const youtubeId = (value: string) => value.match(/(?:v=|youtu\.be\/|embed\/)([\w-]{11})/)?.[1] ?? value.trim()

export function LessonForm({ courseId, initial, pending, onSave }: Props) {
  const [title, setTitle] = useState(initial?.title ?? '')
  const [type, setType] = useState<LessonType>(initial?.type ?? 'ARTICLE')
  const [data, setData] = useState<Record<string, string>>(initial?.data ?? {})
  const set = (values: Record<string, string>) => setData((previous) => ({ ...previous, ...values }))
  const source = data.source ?? 'UPLOAD'
  const [uploading, setUploading] = useState(false)
  const [preview, setPreview] = useState(false)
  // Video tải lên và tài liệu chưa có file thì chưa lưu được
  const needsFile = type === 'DOCUMENT' || (type === 'VIDEO' && source === 'UPLOAD')
  const missingFile = needsFile && !data.assetId
  const quizzes = useQuery({
    queryKey: ['quizzes', courseId],
    queryFn: () => api<{ id: string; title: string }[]>(`/courses/${courseId}/quizzes`),
    enabled: type === 'QUIZ',
  })

  function submit() {
    const clean: Record<string, string> =
      type === 'ARTICLE' ? { markdown: data.markdown ?? '' }
      : type === 'DOCUMENT' ? { assetId: data.assetId ?? '' }
      : type === 'QUIZ' ? { quizId: data.quizId ?? '' }
      : source === 'YOUTUBE' ? { source, youtubeId: youtubeId(data.youtubeId ?? '') }
      : { source, assetId: data.assetId ?? '' }
    onSave({ title: title.trim(), type, data: clean })
  }

  return (
    <form className="space-y-3 rounded-md border border-border bg-muted p-4" onSubmit={onSubmit(submit)}>
      <TextField label="Tên bài" value={title} onChange={(e) => setTitle(e.target.value)} maxLength={200} required />
      {!initial && (
        <Field label="Loại bài">
          {(id) => (
            <Select id={id} value={type} onChange={(e) => { setType(e.target.value as LessonType); setData({}) }}>
              <option value="ARTICLE">Bài đọc</option>
              <option value="VIDEO">Video</option>
              <option value="DOCUMENT">Tài liệu</option>
              <option value="QUIZ">Bài kiểm tra</option>
            </Select>
          )}
        </Field>
      )}
      {type === 'ARTICLE' && (
        <>
          <Field label="Nội dung (Markdown)">
            {(id) => <Textarea id={id} className="min-h-40" value={data.markdown ?? ''} onChange={(e) => set({ markdown: e.target.value })} required />}
          </Field>
          <Button type="button" variant="ghost" size="sm" aria-expanded={preview} onClick={() => setPreview(!preview)}>
            {preview ? 'Ẩn xem trước' : 'Xem trước như học viên thấy'}
          </Button>
          {preview && <Markdown className="rounded-md border border-border bg-background p-3">{data.markdown ?? ''}</Markdown>}
        </>
      )}
      {type === 'VIDEO' && (
        <>
          <Field label="Nguồn video">
            {(id) => (
              <Select id={id} value={source} onChange={(e) => set({ source: e.target.value })}>
                <option value="UPLOAD">Tải file MP4</option>
                <option value="YOUTUBE">YouTube</option>
              </Select>
            )}
          </Field>
          {source === 'YOUTUBE' ? (
            <TextField label="Đường dẫn hoặc mã video YouTube" value={data.youtubeId ?? ''} onChange={(e) => set({ youtubeId: e.target.value })} required />
          ) : (
            <AssetUpload courseId={courseId} label="File MP4" accept="video/mp4" assetId={data.assetId ?? ''} onUploaded={(assetId) => set({ assetId })} onUploadingChange={setUploading} />
          )}
        </>
      )}
      {type === 'DOCUMENT' && (
        <AssetUpload courseId={courseId} label="File PDF hoặc ảnh" accept="application/pdf,image/png,image/jpeg" assetId={data.assetId ?? ''} onUploaded={(assetId) => set({ assetId })} onUploadingChange={setUploading} />
      )}
      {type === 'QUIZ' && (
        <Field label="Bài kiểm tra" hint="Tạo bài kiểm tra ở tab Kiểm tra trước.">
          {(id) => (
            <Select id={id} value={data.quizId ?? ''} onChange={(e) => set({ quizId: e.target.value })} required>
              <option value="">Chọn bài kiểm tra</option>
              {quizzes.data?.map((quiz) => <option key={quiz.id} value={quiz.id}>{quiz.title}</option>)}
            </Select>
          )}
        </Field>
      )}
      {missingFile && !uploading && <p className="text-sm text-muted-foreground">Chọn file để lưu bài.</p>}
      <Button type="submit" disabled={pending || uploading || missingFile}>
        {uploading ? 'Đang tải file lên' : 'Lưu bài'}
      </Button>
    </form>
  )
}
