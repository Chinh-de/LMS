package com.lms.application.query.flashcard;

import java.util.List;
import java.util.UUID;

/** Bộ thẻ, thẻ và thẻ đến hạn của một khóa, cho người đang học và thành viên khóa. */
public interface ViewDecks {

    /** {@code dueCount} là số thẻ đến hạn của người hỏi. */
    record DeckItem(UUID id, String title, int cardCount, int dueCount) {}

    record CardItem(UUID id, String front, String back) {}

    record DueItem(UUID id, String front, String back, int box) {}

    List<DeckItem> decks(UUID actorId, UUID courseId);

    List<CardItem> cards(UUID actorId, UUID deckId);

    List<DueItem> due(UUID actorId, UUID deckId);
}
