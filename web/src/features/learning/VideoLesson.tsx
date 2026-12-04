import { useState } from 'react'
import type { LearningLesson } from '@/shared/api/types'
import { ProgressBar } from '@/shared/ui/layout'
import { ErrorNote } from '@/shared/ui/states'
import { HlsVideo } from './player/HlsVideo'
import { useWatchReporter } from './player/useWatchReporter'
import { YouTubeVideo } from './player/YouTubeVideo'

type Props = {
  enrollmentId: string
  lesson: LearningLesson
  data: Record<string, string>
  onCompleted: () => void
}

export function VideoLesson({ enrollmentId, lesson, data, onCompleted }: Props) {
  const [percent, setPercent] = useState(lesson.watchedPercent)
  // Chốt vị trí xem tiếp lúc mở bài, không nhảy theo mỗi lần lưu
  const [resumeAt] = useState(lesson.positionSeconds)
  const [wasCompleted, setWasCompleted] = useState(lesson.completed)
  const reporter = useWatchReporter(enrollmentId, lesson.lessonId, (result) => {
    setPercent(result.watchedPercent)
    if (result.completed && !wasCompleted) {
      setWasCompleted(true)
      onCompleted()
    }
  })
  const player = { resumeAt, onTime: reporter.tick, onPause: reporter.flush }

  return (
    <div className="space-y-3">
      {data.source === 'YOUTUBE' ? (
        <YouTubeVideo youtubeId={data.youtubeId} {...player} />
      ) : (
        <HlsVideo assetId={data.assetId} {...player} />
      )}
      <ProgressBar percent={percent} label="Phần video đã xem" />
      <p className="text-sm text-muted-foreground">Xem ít nhất 80% video để hoàn thành bài. Phần tua qua không được tính.</p>
      <ErrorNote error={reporter.error} />
    </div>
  )
}
