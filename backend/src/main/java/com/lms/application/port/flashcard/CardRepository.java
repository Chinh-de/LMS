package com.lms.application.port.flashcard;

import com.lms.domain.flashcard.Card;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CardRepository {

    Optional<Card> findCard(UUID id);

    /** Theo {@code position}. */
    List<Card> listByDeck(UUID deckId);

    int countByDeck(UUID deckId);

    /** Vị trí cho thẻ thêm vào cuối bộ. */
    int nextPosition(UUID deckId);

    void add(Card card);

    void save(Card card);

    void deleteCard(UUID cardId);
}
