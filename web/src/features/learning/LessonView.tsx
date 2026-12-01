import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import Markdown from 'react-markdown'
import { api } from '@/shared/api/http'
import { openAsset } from '@/shared/api/media'
import type { LearningLesson, LessonDetail } from '@/shared/api/types'
import { AiText } from '@/shared/ui/ai-text'
import { Button } from '@/shared/ui/button'
import { ErrorNote, QueryView } from '@/shared/ui/states'
import { VideoLesson } from './VideoLesson'

type Props = {
  courseId: string
  enrollmentId: string
  lesson: LearningLesson
  /** Trang ghép phần làm bài kiểm tra, vì feature này không biết feature quiz. */
  renderQuiz: (quizId: string) => ReactNode
}

export function LessonView({ courseId, enrollmentId, lesson, renderQuiz }: Props) {
  const client = useQueryClient()
  const refresh = () => client.invalidateQueries({ queryKey: ['learning', courseId] })
  const detail = useQuery({
    queryKey: ['lesson', courseId, lesson.lessonId],
    queryFn: () => api<LessonDetail>(`/courses/${courseId}/learning/lessons/${lesson.lessonId}`),
  })
  const complete = useMutation({
    mutationFn: () => api(`/enrollments/${enrollmentId}/lessons/${lesson.lessonId}/completion`, { method: 'POST' }),
    onSuccess: refresh,
  })
  const download = useMutation({ mutationFn: openAsset })
  const manual = lesson.type === 'ARTICLE' || lesson.type === 'DOCUMENT'

  return (
    <article className="space-y-5">
      <h1 className="text-2xl font-bold break-words">{lesson.title}</h1>
      <QueryView query={detail}>
        {(content) => (
          <>
            {content.type === 'VIDEO' && (
              <VideoLesson key={lesson.lessonId} enrollmentId={enrollmentId} lesson={lesson} data={content.data} onCompleted={refresh} />
            )}
            {content.type === 'ARTICLE' && (
              // react-markdown không render HTML thô
              <>
                <div className="prose-lesson max-w-[65ch]">
                  <Markdown>{content.data.markdown}</Markdown>
                </div>
                <AiText key={lesson.lessonId} path={`/courses/${courseId}/learning/lessons/${lesson.lessonId}/summary`} label="Tóm tắt bài này bằng AI" />
              </>
            )}
            {content.type === 'DOCUMENT' && (
              <Button variant="outline" onClick={() => download.mutate(content.data.assetId)}>
                Tải tài liệu của bài
              </Button>
            )}
            {content.type === 'QUIZ' && renderQuiz(content.data.quizId)}
            {content.attachments.length > 0 && (
              <section>
                <h2 className="mb-2 text-lg font-semibold">Tài liệu đính kèm</h2>
                <ul className="flex flex-wrap gap-2">
                  {content.attachments.map((file) => (
                    <li key={file.assetId}>
                      <Button variant="outline" size="sm" onClick={() => download.mutate(file.assetId)}>
                        {file.name}
                      </Button>
                    </li>
                  ))}
                </ul>
              </section>
            )}
          </>
        )}
      </QueryView>
      <ErrorNote error={complete.error ?? download.error} />
      {lesson.completed ? (
        <p className="font-bold text-link">Bạn đã hoàn thành bài này.</p>
      ) : (
        manual && (
          <Button onClick={() => complete.mutate()} disabled={complete.isPending}>
            Đánh dấu đã học xong
          </Button>
        )
      )}
    </article>
  )
}
