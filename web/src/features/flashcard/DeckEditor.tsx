import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import { Button } from '@/shared/ui/button'
import { TextField, onSubmit } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote, QueryView } from '@/shared/ui/states'
import { CardForm } from './CardForm'
import type { Card, CardDraft, Deck, DeckSummary } from './types'

type Props = { courseId: string; deck: DeckSummary; onClose: () => void }

/** Soạn một bộ thẻ: đổi tên, xóa bộ, thêm, sửa, xóa thẻ. */
export function DeckEditor({ courseId, deck, onClose }: Props) {
  const client = useQueryClient()
  const [editing, setEditing] = useState<string | null>(null)
  const cardsKey = ['flashcard-cards', deck.id]
  const refresh = () =>
    Promise.all([
      client.invalidateQueries({ queryKey: cardsKey }),
      client.invalidateQueries({ queryKey: ['flashcard-decks', courseId] }),
    ])
  const cards = useQuery({ queryKey: cardsKey, queryFn: () => api<Card[]>(`/decks/${deck.id}/cards`) })
  const rename = useMutation({
    mutationFn: (title: string) => api<Deck>(`/decks/${deck.id}`, { method: 'PUT', body: { title } }),
    onSuccess: refresh,
  })
  const remove = useMutation({
    mutationFn: () => api(`/decks/${deck.id}`, { method: 'DELETE' }),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: ['flashcard-decks', courseId] })
      onClose()
    },
  })
  const add = useMutation({
    mutationFn: ({ draft }: { draft: CardDraft; form: HTMLFormElement }) =>
      api<Card>(`/decks/${deck.id}/cards`, { method: 'POST', body: draft }),
    onSuccess: (_card, input) => {
      input.form.reset()
      return refresh()
    },
  })
  const edit = useMutation({
    mutationFn: ({ id, draft }: { id: string; draft: CardDraft }) =>
      api<Card>(`/cards/${id}`, { method: 'PUT', body: draft }),
    onSuccess: () => {
      setEditing(null)
      return refresh()
    },
  })
  const removeCard = useMutation({
    mutationFn: (id: string) => api(`/cards/${id}`, { method: 'DELETE' }),
    onSuccess: refresh,
  })
  const full = deck.cardCount >= 200

  return (
    <div className="space-y-4">
      <Panel
        title={deck.title}
        actions={
          <Button variant="outline" onClick={onClose}>
            Về danh sách bộ thẻ
          </Button>
        }
      >
        <form
          key={deck.title}
          className="flex flex-wrap items-end gap-2"
          onSubmit={onSubmit((data) => rename.mutate(String(data.get('title')).trim()))}
        >
          <div className="min-w-60 flex-1">
            <TextField label="Tên bộ thẻ" name="title" required maxLength={200} defaultValue={deck.title} />
          </div>
          <Button type="submit" variant="outline" disabled={rename.isPending}>
            Đổi tên
          </Button>
          <Button
            type="button"
            variant="destructive"
            disabled={remove.isPending}
            onClick={() => {
              if (window.confirm(`Xóa bộ thẻ "${deck.title}" cùng ${deck.cardCount} thẻ và lịch ôn của học viên?`)) remove.mutate()
            }}
          >
            Xóa bộ thẻ
          </Button>
        </form>
        <div className="mt-2 space-y-2">
          <ErrorNote error={rename.error ?? remove.error} />
        </div>
      </Panel>
      <Panel title="Thêm thẻ">
        {full ? (
          <p className="font-bold">Bộ thẻ đã đủ 200 thẻ.</p>
        ) : (
          <CardForm submitLabel="Thêm thẻ" pending={add.isPending} error={add.error} onSave={(draft, form) => add.mutate({ draft, form })} />
        )}
      </Panel>
      <Panel title={`Thẻ trong bộ (${deck.cardCount} / 200)`}>
        <ErrorNote error={removeCard.error} />
        <QueryView query={cards} isEmpty={(data) => data.length === 0} empty={<p className="text-muted-foreground">Chưa có thẻ nào.</p>}>
          {(data) => (
            <ol className="divide-y divide-border">
              {data.map((card, i) => (
                <li key={card.id} className="py-3">
                  {editing === card.id ? (
                    <CardForm
                      card={card}
                      submitLabel="Lưu thẻ"
                      pending={edit.isPending}
                      error={edit.error}
                      onSave={(draft) => edit.mutate({ id: card.id, draft })}
                      onCancel={() => setEditing(null)}
                    />
                  ) : (
                    <div className="flex flex-wrap items-start gap-3">
                      <span className="w-8 font-bold">{i + 1}.</span>
                      <div className="min-w-0 flex-1 break-words whitespace-pre-line">
                        <p className="font-bold">{card.front}</p>
                        <p className="text-muted-foreground">{card.back}</p>
                      </div>
                      <Button variant="outline" size="sm" onClick={() => setEditing(card.id)}>
                        Sửa
                      </Button>
                      <Button
                        variant="ghost"
                        size="sm"
                        disabled={removeCard.isPending}
                        onClick={() => {
                          if (window.confirm(`Xóa thẻ "${card.front}"?`)) removeCard.mutate(card.id)
                        }}
                      >
                        Xóa
                      </Button>
                    </div>
                  )}
                </li>
              ))}
            </ol>
          )}
        </QueryView>
      </Panel>
    </div>
  )
}
