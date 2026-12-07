package com.lms.application.usecase.flashcard;

import java.util.UUID;

/** Soạn bộ thẻ và thẻ của một khóa; chỉ giảng viên của khóa. */
public interface ManageDecks {

    record DeckView(UUID id, UUID courseId, String title, int cardCount) {}

    record CardView(UUID id, UUID deckId, String front, String back) {}

    DeckView createDeck(UUID actorId, UUID courseId, String title);

    DeckView renameDeck(UUID actorId, UUID deckId, String title);

    /** Xóa kèm mọi thẻ trong bộ. */
    void deleteDeck(UUID actorId, UUID deckId);

    CardView addCard(UUID actorId, UUID deckId, String front, String back);

    CardView editCard(UUID actorId, UUID cardId, String front, String back);

    void deleteCard(UUID actorId, UUID cardId);
}
