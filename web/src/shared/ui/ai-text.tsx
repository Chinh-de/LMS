import { useMutation } from '@tanstack/react-query'
import Markdown from 'react-markdown'
import { useAiAvailable } from '@/shared/api/ai'
import { api } from '@/shared/api/http'
import { Button } from './button'
import { ErrorNote } from './states'

/** Nút nhờ AI viết một đoạn. Chỉ gọi khi người dùng bấm, và luôn ghi rõ đây là nội dung do AI tạo. */
export function AiText({ path, label }: { path: string; label: string }) {
  const available = useAiAvailable()
  const request = useMutation({ mutationFn: () => api<{ text: string }>(path, { method: 'POST' }) })
  if (!available) return null

  return (
    <div className="space-y-3">
      <Button type="button" variant="outline" onClick={() => request.mutate()} disabled={request.isPending}>
        {request.isPending ? 'AI đang viết' : label}
      </Button>
      <ErrorNote error={request.error} />
      {request.data && (
        <section aria-live="polite" className="rounded-xl border-2 border-border-strong bg-muted p-4">
          <p className="mb-2 text-sm text-muted-foreground">Nội dung do AI tạo, có thể sai. Hãy đối chiếu lại.</p>
          {/* react-markdown không render HTML thô */}
          <div className="prose-lesson max-w-[65ch]"><Markdown>{request.data.text}</Markdown></div>
        </section>
      )}
    </div>
  )
}
