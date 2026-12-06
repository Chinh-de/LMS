package com.lms.application.port.flashcard;

import com.lms.domain.flashcard.Deck;

import java.util.Optional;
import java.util.UUID;

public interface DeckRepository {

    Optional<Deck> findById(UUID id);

    /** Khóa dòng của bộ thẻ đến hết transaction, để đếm rồi thêm thẻ không vượt giới hạn. */
    Optional<Deck> findForUpdate(UUID id);

    void add(Deck deck);

    void save(Deck deck);

    /** Xóa kèm thẻ của bộ. */
    void deleteDeck(UUID deckId);
}
