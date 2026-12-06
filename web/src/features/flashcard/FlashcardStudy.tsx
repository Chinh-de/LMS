import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { api } from '@/shared/api/http'
import { Button } from '@/shared/ui/button'
import { Panel } from '@/shared/ui/layout'
import { QueryView } from '@/shared/ui/states'
import { StudySession } from './StudySession'
import type { DeckSummary } from './types'

export function FlashcardStudy() {
  const { courseId = '' } = useParams()
  const client = useQueryClient()
  const [studying, setStudying] = useState<DeckSummary | null>(null)
  const decks = useQuery({
    queryKey: ['flashcard-decks', courseId],
    queryFn: () => api<DeckSummary[]>(`/courses/${courseId}/decks`),
  })

  if (studying) {
    return (
      <StudySession
        deckId={studying.id}
        title={studying.title}
        onClose={() => {
          client.removeQueries({ queryKey: ['flashcard-due', studying.id] })
          setStudying(null)
        }}
      />
    )
  }

  return (
    <Panel
      title="Bộ thẻ của khóa"
      actions={
        <Button asChild variant="outline">
          <Link to={`/learn/${courseId}`}>Quay lại bài học</Link>
        </Button>
      }
    >
      <QueryView
        query={decks}
        isEmpty={(data) => data.length === 0}
        empty={<p className="text-muted-foreground">Khóa này chưa có bộ thẻ.</p>}
      >
        {(data) => (
          <ul className="divide-y divide-border">
            {data.map((deck) => (
              <li key={deck.id} className="flex flex-wrap items-center gap-3 py-3">
                <div className="min-w-0 flex-1 break-words">
                  <p className="font-bold">{deck.title}</p>
                  <p className="text-sm text-muted-foreground">
                    {deck.cardCount} thẻ, {deck.dueCount === 0 ? 'chưa có thẻ đến hạn' : `${deck.dueCount} thẻ đến hạn`}
                  </p>
                </div>
                <Button disabled={deck.dueCount === 0} onClick={() => setStudying(deck)}>
                  Ôn ngay
                </Button>
              </li>
            ))}
          </ul>
        )}
      </QueryView>
    </Panel>
  )
}
