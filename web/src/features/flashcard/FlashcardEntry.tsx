import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { api } from '@/shared/api/http'
import { Button } from '@/shared/ui/button'
import type { DeckSummary } from './types'

/** Lối vào ở trang học; khóa chưa có bộ thẻ hoặc tải lỗi thì không hiện. */
export function FlashcardEntry({ courseId }: { courseId: string }) {
  const decks = useQuery({
    queryKey: ['flashcard-decks', courseId],
    queryFn: () => api<DeckSummary[]>(`/courses/${courseId}/decks`),
  })
  if (!decks.data?.length) return null
  const due = decks.data.reduce((sum, deck) => sum + deck.dueCount, 0)

  return (
    <Button asChild variant="outline" size="sm">
      <Link to={`/learn/${courseId}/flashcards`}>{due > 0 ? `Ôn thẻ (${due} thẻ đến hạn)` : 'Ôn thẻ'}</Link>
    </Button>
  )
}
