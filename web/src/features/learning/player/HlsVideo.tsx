import { useQuery } from '@tanstack/react-query'
import { useEffect, useRef, useState } from 'react'
import { api } from '@/shared/api/http'
import { ErrorNote, Skeleton } from '@/shared/ui/states'

export type PlayerProps = {
  resumeAt: number
  onTime: (time: number, duration: number) => void
  onPause: () => void
}

export function HlsVideo({ assetId, resumeAt, onTime, onPause }: PlayerProps & { assetId: string }) {
  const video = useRef<HTMLVideoElement>(null)
  const [failed, setFailed] = useState(false)
  const playback = useQuery({
    queryKey: ['playback', assetId],
    queryFn: () => api<{ playlistUrl: string }>(`/media/${assetId}/playback`, { method: 'POST' }),
    staleTime: 60 * 60 * 1000,
  })
  const source = playback.data?.playlistUrl

  useEffect(() => {
    const element = video.current
    if (!element || !source) return
    let destroy: (() => void) | undefined
    let cancelled = false
    if (element.canPlayType('application/vnd.apple.mpegurl')) {
      element.src = source
    } else {
      // Chỉ tải thư viện khi thật sự có video
      void import('hls.js').then(({ default: Hls }) => {
        if (cancelled) return
        const hls = new Hls()
        hls.on(Hls.Events.ERROR, (_event, data) => data.fatal && setFailed(true))
        hls.loadSource(source)
        hls.attachMedia(element)
        destroy = () => hls.destroy()
      })
    }
    return () => {
      cancelled = true
      destroy?.()
    }
  }, [source])

  if (playback.isPending) return <Skeleton lines={4} />
  if (playback.isError) return <ErrorNote error={playback.error} />
  return (
    <div className="space-y-2">
      {failed && <ErrorNote error={new Error('player')} />}
      <video
        ref={video}
        controls
        playsInline
        className="aspect-video w-full rounded-lg border-[3px] border-border-strong bg-black"
        onLoadedMetadata={(event) => {
          // Xem tiếp từ chỗ dừng, trừ khi đã gần hết
          const element = event.currentTarget
          if (resumeAt > 0 && resumeAt < element.duration - 5) element.currentTime = resumeAt
        }}
        onTimeUpdate={(event) => {
          const element = event.currentTarget
          if (!element.paused && !element.seeking) onTime(element.currentTime, element.duration)
        }}
        onPause={onPause}
        onEnded={(event) => {
          onTime(event.currentTarget.duration, event.currentTarget.duration)
          onPause()
        }}
      />
    </div>
  )
}
