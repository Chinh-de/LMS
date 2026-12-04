import { useEffect, useRef } from 'react'
import type { PlayerProps } from './HlsVideo'

type YouTubePlayer = { getCurrentTime(): number; getDuration(): number; getPlayerState(): number; destroy(): void }
type YouTubeApi = {
  Player: new (element: HTMLElement, options: object) => YouTubePlayer
}
declare global {
  interface Window {
    YT?: YouTubeApi
    onYouTubeIframeAPIReady?: () => void
  }
}

const PLAYING = 1
const PAUSED = 2
const ENDED = 0
let loading: Promise<YouTubeApi> | null = null

function loadApi(): Promise<YouTubeApi> {
  loading ??= new Promise((resolve) => {
    if (window.YT?.Player) return resolve(window.YT)
    window.onYouTubeIframeAPIReady = () => resolve(window.YT!)
    const script = document.createElement('script')
    script.src = 'https://www.youtube.com/iframe_api'
    document.head.append(script)
  })
  return loading
}

export function YouTubeVideo({ youtubeId, resumeAt, onTime, onPause }: PlayerProps & { youtubeId: string }) {
  const container = useRef<HTMLDivElement>(null)
  const handlers = useRef({ onTime, onPause, resumeAt })
  useEffect(() => {
    handlers.current = { ...handlers.current, onTime, onPause }
  })

  useEffect(() => {
    const host = container.current
    if (!host) return
    let player: YouTubePlayer | undefined
    let timer: number | undefined
    let cancelled = false
    // YouTube thay phần tử này bằng iframe nên không giao cho React quản lý
    const target = host.appendChild(document.createElement('div'))
    void loadApi().then((api) => {
      if (cancelled) return
      player = new api.Player(target, {
        videoId: youtubeId,
        width: '100%',
        height: '100%',
        playerVars: { start: Math.floor(handlers.current.resumeAt), rel: 0 },
        events: {
          onStateChange: (event: { data: number }) => {
            if (event.data === PAUSED || event.data === ENDED) handlers.current.onPause()
          },
        },
      })
      timer = window.setInterval(() => {
        if (player?.getPlayerState?.() === PLAYING) {
          handlers.current.onTime(player.getCurrentTime(), player.getDuration())
        }
      }, 500)
    })
    return () => {
      cancelled = true
      window.clearInterval(timer)
      player?.destroy()
      host.replaceChildren()
    }
  }, [youtubeId])

  return <div ref={container} className="aspect-video w-full overflow-hidden rounded-lg border-[3px] border-border-strong bg-black" />
}
