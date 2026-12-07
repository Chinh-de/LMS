import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import { Button } from '@/shared/ui/button'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'
import type { DueCard, ReviewResult } from './types'

type Props = { deckId: string; title: string; onClose: () => void }

/** Ôn lần lượt các thẻ đến hạn: xem mặt trước, lật thẻ, tự đánh giá nhớ hay quên. */
export function StudySession({ deckId, title, onClose }: Props) {
  const client = useQueryClient()
  // Danh sách chốt lúc bắt đầu; thẻ đã ôn không hiện lại trong phiên này
  const due = useQuery({
    queryKey: ['flashcard-due', deckId],
    queryFn: () => api<DueCard[]>(`/decks/${deckId}/due`),
    staleTime: Infinity,
  })
  const [index, setIndex] = useState(0)
  const [flipped, setFlipped] = useState(false)
  const [tally, setTally] = useState({ remembered: 0, forgotten: 0 })
  const grade = useMutation({
    mutationFn: ({ card, remembered }: { card: DueCard; remembered: boolean }) =>
      api<ReviewResult>(`/cards/${card.id}/review`, { method: 'POST', body: { remembered } }),
    onSuccess: (_result, { remembered }) => {
      setTally((t) => (remembered ? { ...t, remembered: t.remembered + 1 } : { ...t, forgotten: t.forgotten + 1 }))
      setFlipped(false)
      setIndex((i) => i + 1)
      return client.invalidateQueries({ queryKey: ['flashcard-decks'] })
    },
  })
  const back = (
    <Button variant="outline" onClick={onClose}>
      Về danh sách bộ thẻ
    </Button>
  )

  return (
    <Panel title={title} actions={back}>
      <QueryView query={due} isEmpty={(cards) => cards.length === 0} empty={<p className="font-bold">Không có thẻ đến hạn</p>}>
        {(cards) => {
          const card = cards[index]
          if (!card) {
            return (
              <p role="status" className="font-bold">
                Đã ôn xong {cards.length} thẻ. Nhớ {tally.remembered}, quên {tally.forgotten}.
              </p>
            )
          }
          return (
            <div className="space-y-4">
              <p className="text-sm text-muted-foreground">
                Thẻ {index + 1} / {cards.length}, hộp {card.box}
              </p>
              <div className="rounded-xl border-[3px] border-border-strong bg-muted p-6 text-center shadow-clay">
                <p className="text-sm text-muted-foreground">Mặt trước</p>
                <p className="font-heading text-2xl font-semibold break-words whitespace-pre-line">{card.front}</p>
                {flipped && (
                  <>
                    <hr className="my-4 border-border" />
                    <p className="text-sm text-muted-foreground">Mặt sau</p>
                    <p className="text-lg break-words whitespace-pre-line">{card.back}</p>
                  </>
                )}
              </div>
              <ErrorNote error={grade.error} />
              <div className="flex flex-wrap justify-center gap-2">
                {flipped ? (
                  <>
                    <Button disabled={grade.isPending} onClick={() => grade.mutate({ card, remembered: true })}>
                      Nhớ
                    </Button>
                    <Button variant="secondary" disabled={grade.isPending} onClick={() => grade.mutate({ card, remembered: false })}>
                      Quên
                    </Button>
                  </>
                ) : (
                  <Button onClick={() => setFlipped(true)}>Lật thẻ</Button>
                )}
              </div>
            </div>
          )
        }}
      </QueryView>
    </Panel>
  )
}
