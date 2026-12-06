import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { api } from '@/shared/api/http'
import { Button } from '@/shared/ui/button'
import { TextField, onSubmit } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'
import { DeckEditor } from './DeckEditor'
import type { Deck, DeckSummary } from './types'

export function FlashcardManager() {
  const { courseId = '' } = useParams()
  const client = useQueryClient()
  const [editing, setEditing] = useState<string | null>(null)
  const decks = useQuery({
    queryKey: ['flashcard-decks', courseId],
    queryFn: () => api<DeckSummary[]>(`/courses/${courseId}/decks`),
  })
  const create = useMutation({
    mutationFn: ({ title }: { title: string; form: HTMLFormElement }) =>
      api<Deck>(`/courses/${courseId}/decks`, { method: 'POST', body: { title } }),
    onSuccess: (deck, input) => {
      input.form.reset()
      setEditing(deck.id)
      return client.invalidateQueries({ queryKey: ['flashcard-decks', courseId] })
    },
  })

  const deck = decks.data?.find((d) => d.id === editing)
  if (deck) return <DeckEditor courseId={courseId} deck={deck} onClose={() => setEditing(null)} />

  return (
    <div className="space-y-4">
      <Panel
        title="Tạo bộ thẻ"
        actions={
          <Button asChild variant="outline">
            <Link to={`/teach/${courseId}`}>Quay lại khóa</Link>
          </Button>
        }
      >
        <form
          className="flex flex-wrap items-end gap-2"
          onSubmit={onSubmit((data, form) => create.mutate({ title: String(data.get('title')).trim(), form }))}
        >
          <div className="min-w-60 flex-1">
            <TextField label="Tên bộ thẻ" name="title" required maxLength={200} />
          </div>
          <Button type="submit" disabled={create.isPending}>
            Tạo bộ thẻ
          </Button>
        </form>
        <div className="mt-2">
          <ErrorNote error={create.error} />
        </div>
      </Panel>
      <Panel title="Bộ thẻ của khóa">
        <QueryView
          query={decks}
          isEmpty={(data) => data.length === 0}
          empty={<p className="text-muted-foreground">Chưa có bộ thẻ nào.</p>}
        >
          {(data) => (
            <ul className="divide-y divide-border">
              {data.map((d) => (
                <li key={d.id} className="flex flex-wrap items-center gap-3 py-3">
                  <div className="min-w-0 flex-1 break-words">
                    <p className="font-bold">{d.title}</p>
                    <p className="text-sm text-muted-foreground">{d.cardCount} / 200 thẻ</p>
                  </div>
                  <Button variant="outline" size="sm" onClick={() => setEditing(d.id)}>
                    Soạn thẻ
                  </Button>
                </li>
              ))}
            </ul>
          )}
        </QueryView>
      </Panel>
    </div>
  )
}
