/** Bộ thẻ trong danh sách; {@code dueCount} là số thẻ đến hạn của người đang xem. */
export type DeckSummary = { id: string; title: string; cardCount: number; dueCount: number }

export type Deck = { id: string; courseId: string; title: string; cardCount: number }

export type Card = { id: string; front: string; back: string }

export type CardDraft = { front: string; back: string }

export type DueCard = Card & { box: number }

export type ReviewResult = { box: number; dueAt: string }
