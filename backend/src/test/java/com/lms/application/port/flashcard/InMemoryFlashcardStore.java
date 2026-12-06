package com.lms.application.port.flashcard;

import com.lms.domain.flashcard.Card;
import com.lms.domain.flashcard.Deck;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Fake trong bộ nhớ cho unit test của flashcard: bộ thẻ và thẻ. */
public final class InMemoryFlashcardStore implements DeckRepository, CardRepository {

    private final Map<UUID, Deck> decks = new LinkedHashMap<>();
    private final Map<UUID, Card> cards = new LinkedHashMap<>();

    @Override
    public Optional<Deck> findById(UUID id) {
        return Optional.ofNullable(decks.get(id));
    }

    @Override
    public Optional<Deck> findForUpdate(UUID id) {
        return findById(id);
    }

    @Override
    public void add(Deck deck) {
        decks.put(deck.id(), deck);
    }

    @Override
    public void save(Deck deck) {
        decks.put(deck.id(), deck);
    }

    @Override
    public void deleteDeck(UUID deckId) {
        decks.remove(deckId);
        cards.values().removeIf(c -> c.deckId().equals(deckId));
    }

    @Override
    public Optional<Card> findCard(UUID id) {
        return Optional.ofNullable(cards.get(id));
    }

    @Override
    public List<Card> listByDeck(UUID deckId) {
        return cards.values().stream()
                .filter(c -> c.deckId().equals(deckId))
                .sorted(Comparator.comparingInt(Card::position))
                .toList();
    }

    @Override
    public int countByDeck(UUID deckId) {
        return (int) cards.values().stream().filter(c -> c.deckId().equals(deckId)).count();
    }

    @Override
    public int nextPosition(UUID deckId) {
        return listByDeck(deckId).stream().mapToInt(Card::position).max().orElse(-1) + 1;
    }

    @Override
    public void add(Card card) {
        cards.put(card.id(), card);
    }

    @Override
    public void save(Card card) {
        cards.put(card.id(), card);
    }

    @Override
    public void deleteCard(UUID cardId) {
        cards.remove(cardId);
    }
}
