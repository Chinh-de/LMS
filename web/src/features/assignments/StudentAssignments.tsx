import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import { openAsset } from '@/shared/api/media'
import type { Assignment } from '@/shared/api/types'
import { formatDateTime } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Panel } from '@/shared/ui/layout'
import { Markdown } from '@/shared/ui/markdown'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'
import { SubmissionForm, type MySubmission } from './SubmissionForm'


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
            {work.score !== null ? (
              <div className="rounded-md border-2 border-border-strong bg-muted p-3">
                <p className="font-bold">Điểm: {work.score}/{assignment.maxScore}</p>
                {work.comment && <><p className="font-bold">Nhận xét</p><Markdown>{work.comment}</Markdown></>}
                <p className="mt-2 text-muted-foreground">Bài đã nộp</p><Markdown>{work.text}</Markdown>
                <div className="mt-2 flex flex-wrap gap-2">
                  {work.files.map((file) => (
                    <Button key={file.assetId} variant="outline" size="sm" onClick={() => download.mutate(file.assetId)}>{file.name}</Button>
                  ))}
                </div>
              </div>
            ) : (
              // Đổi key khi dữ liệu đổi để form bắt đầu từ bản vừa nộp
              <SubmissionForm key={work.submittedAt ?? 'new'} courseId={courseId} assignmentId={assignment.id} work={work}
                onSubmitted={() => void client.invalidateQueries({ queryKey: key })} />
            )}
          </div>
        )}
      </QueryView>
      <ErrorNote error={download.error} />
    </Panel>
  )
}
