import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import { openAsset, uploadFile } from '@/shared/api/media'
import type { Attachment } from '@/shared/api/types'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { FilePreview } from '@/shared/ui/file-preview'
import { Field, onSubmit, Textarea } from '@/shared/ui/form'
import { Markdown } from '@/shared/ui/markdown'
import { ErrorNote } from '@/shared/ui/states'

/** Giới hạn của bài nộp, phải khớp với Submission ở backend. */
const MAX_FILES = 5

export type MySubmission = {
  dueAt: string
  text: string
  files: Attachment[]
  submittedAt: string | null
  score: number | null
  comment: string | null
}

type Props = { courseId: string; assignmentId: string; work: MySubmission; onSubmitted: () => void }

/** Bài làm và tối đa 5 file; file mới được thêm vào danh sách, không thay file đã nộp. */
export function SubmissionForm({ courseId, assignmentId, work, onSubmitted }: Props) {
  const [files, setFiles] = useState<Attachment[]>(work.files)
  // File chọn trong lần này, để xem trước ảnh mà không phải tải lại từ kho
  const [local, setLocal] = useState<Record<string, File>>({})
  const [tooMany, setTooMany] = useState(false)
  // Xét hạn một lần lúc mở; server vẫn kiểm tra lại khi nộp
  const [overdue] = useState(() => new Date(work.dueAt).getTime() < Date.now())
  const add = useMutation({
    mutationFn: async (picked: File[]) => {
      for (const file of picked) {
        const { assetId } = await uploadFile(courseId, file)
        setFiles((current) => [...current, { assetId, name: file.name }])
        setLocal((current) => ({ ...current, [assetId]: file }))
      }
    },
  })
  const submit = useMutation({
    mutationFn: (text: string) => api(`/assignments/${assignmentId}/submission`, { method: 'PUT', body: { text, files } }),
    onSuccess: onSubmitted,
  })

  if (overdue) {
    // Không nộp được nữa nhưng vẫn xem lại được bài đã nộp trong lúc chờ chấm
    return (
      <div className="space-y-2">
        <p className="text-sm text-muted-foreground">Đã quá hạn nộp. Liên hệ giảng viên nếu bạn cần gia hạn.</p>
        {work.text && <Markdown>{work.text}</Markdown>}
        <div className="flex flex-wrap gap-2">
          {work.files.map((file) => (
            <Button key={file.assetId} variant="outline" size="sm" onClick={() => void openAsset(file.assetId)}>{file.name}</Button>
          ))}
        </div>
      </div>
    )
  }

  function pick(picked: File[]) {
    setTooMany(files.length + picked.length > MAX_FILES)
    if (files.length + picked.length <= MAX_FILES) add.mutate(picked)
  }

  return (
    <form className="space-y-3" onSubmit={onSubmit((data) => submit.mutate(field(data, 'text')))}>
      <Field label="Bài làm" hint="Viết được Markdown">{(id) => <Textarea id={id} name="text" defaultValue={work.text} maxLength={10000} />}</Field>
      {files.length > 0 && (
        <ul className="space-y-2">
          {files.map((file) => (
            <li key={file.assetId} className="space-y-1">
              <div className="flex items-center gap-2">
                <span className="min-w-0 flex-1 break-words">{file.name}</span>
                <Button type="button" variant="ghost" size="sm" aria-label={`Gỡ ${file.name}`}
                  onClick={() => setFiles(files.filter((f) => f.assetId !== file.assetId))}>Gỡ</Button>
              </div>
              {local[file.assetId]?.type.startsWith('image/') && <FilePreview file={local[file.assetId]} alt={file.name} />}
            </li>
          ))}
        </ul>
      )}
      <Field label="Thêm file" hint={`PDF, PNG hoặc JPEG, tối đa ${MAX_FILES} file`}>
        {(id) => (
          <input id={id} type="file" multiple accept="application/pdf,image/png,image/jpeg" className="block min-h-11 w-full"
            disabled={add.isPending} onChange={(e) => { pick([...(e.target.files ?? [])]); e.target.value = '' }} />
        )}
      </Field>
      {tooMany && <p role="alert" className="text-sm text-destructive">Tối đa {MAX_FILES} file cho một bài nộp.</p>}
      <ErrorNote error={add.error ?? submit.error} />
      <Button type="submit" disabled={submit.isPending || add.isPending}>
        {add.isPending ? 'Đang tải file lên' : submit.isPending ? 'Đang nộp' : work.submittedAt ? 'Nộp lại' : 'Nộp bài'}
      </Button>
    </form>
  )
}
