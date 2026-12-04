import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import { openAsset, uploadFile } from '@/shared/api/media'
import type { Assignment, Attachment } from '@/shared/api/types'
import { field, formatDateTime } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Textarea } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { Markdown } from '@/shared/ui/markdown'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'

type MySubmission = {
  dueAt: string
  text: string
  files: Attachment[]
  submittedAt: string | null
  score: number | null
  comment: string | null
}

export function StudentAssignments({ courseId }: { courseId: string }) {
  const list = useQuery({ queryKey: ['assignments', courseId], queryFn: () => api<Assignment[]>(`/courses/${courseId}/assignments`) })
  return (
    <QueryView query={list} isEmpty={(d) => d.length === 0} empty={<Empty title="Khóa này chưa có bài tập" />}>
      {(items) => (
        <div className="space-y-4">
          {items.map((assignment) => (
            <AssignmentCard key={assignment.id} courseId={courseId} assignment={assignment} />
          ))}
        </div>
      )}
    </QueryView>
  )
}

function AssignmentCard({ courseId, assignment }: { courseId: string; assignment: Assignment }) {
  const client = useQueryClient()
  const key = ['submission', assignment.id]
  const mine = useQuery({ queryKey: key, queryFn: () => api<MySubmission>(`/assignments/${assignment.id}/submission`) })
  const submit = useMutation({
    mutationFn: async ({ text, picked, kept }: { text: string; picked: File | null; kept: Attachment[] }) => {
      // File mới thay cho file đã nộp trước đó
      const files = picked ? [{ assetId: (await uploadFile(courseId, picked)).assetId, name: picked.name }] : kept
      await api(`/assignments/${assignment.id}/submission`, { method: 'PUT', body: { text, files } })
    },
    onSuccess: () => client.invalidateQueries({ queryKey: key }),
  })
  const download = useMutation({ mutationFn: openAsset })

  return (
    <Panel title={assignment.title}>
      <Markdown className="mb-3">{assignment.instructions}</Markdown>
      <QueryView query={mine}>
        {(work) => (
          <div className="space-y-3">
            <p className="text-sm text-muted-foreground">
              Hạn nộp của bạn: {formatDateTime(work.dueAt)}. Thang điểm {assignment.maxScore}.
              {work.submittedAt && ` Đã nộp lúc ${formatDateTime(work.submittedAt)}.`}
            </p>
            {work.files.map((file) => (
              <Button key={file.assetId} variant="outline" size="sm" onClick={() => download.mutate(file.assetId)}>
                {file.name}
              </Button>
            ))}
            {work.score !== null ? (
              <div className="rounded-md border-2 border-border-strong bg-muted p-3">
                <p className="font-bold">Điểm: {work.score}/{assignment.maxScore}</p>
                {work.comment && <><p className="font-bold">Nhận xét</p><Markdown>{work.comment}</Markdown></>}
                <p className="mt-2 text-muted-foreground">Bài đã nộp</p><Markdown>{work.text}</Markdown>
              </div>
            ) : (
              <form
                className="space-y-3"
                onSubmit={onSubmit((data) => {
                  const picked = data.get('file') as File
                  submit.mutate({ text: field(data, 'text'), picked: picked.size ? picked : null, kept: work.files })
                })}
              >
                <Field label="Bài làm" hint="Viết được Markdown">{(id) => <Textarea id={id} name="text" defaultValue={work.text} maxLength={10000} />}</Field>
                <Field label="File đính kèm" hint="PDF, PNG hoặc JPEG">
                  {(id) => <input id={id} name="file" type="file" accept="application/pdf,image/png,image/jpeg" className="block min-h-11 w-full" />}
                </Field>
                <Button type="submit" disabled={submit.isPending}>
                  {submit.isPending ? 'Đang nộp' : work.submittedAt ? 'Nộp lại' : 'Nộp bài'}
                </Button>
              </form>
            )}
          </div>
        )}
      </QueryView>
      <ErrorNote error={submit.error ?? download.error} />
    </Panel>
  )
}
