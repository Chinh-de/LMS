package com.lms.application.port.flashcard;

import com.lms.domain.flashcard.Card;
import com.lms.domain.flashcard.Deck;
import com.lms.domain.flashcard.ReviewState;
import com.lms.kernel.ConflictException;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Fake trong bộ nhớ cho unit test của flashcard: bộ thẻ, thẻ và lịch ôn. */
public final class InMemoryFlashcardStore implements DeckRepository, CardRepository, ReviewStateRepository {

    private record Key(UUID userId, UUID cardId) {}

    private final Map<UUID, Deck> decks = new LinkedHashMap<>();
    private final Map<UUID, Card> cards = new LinkedHashMap<>();
    private final Map<Key, ReviewState> states = new LinkedHashMap<>();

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
        listByDeck(deckId).forEach(c -> deleteCard(c.id()));
    }

    @Override
    public List<Summary> listByCourse(UUID courseId, UUID userId, Instant now) {
        return decks.values().stream()
                .filter(d -> d.courseId().equals(courseId))
                .map(d -> new Summary(d, countByDeck(d.id()), dueCards(userId, d.id(), now).size()))
                .toList();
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
        return listByDeck(deckId).size();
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
        states.keySet().removeIf(k -> k.cardId().equals(cardId));
    }

    @Override
    public Optional<ReviewState> find(UUID userId, UUID cardId) {
        return Optional.ofNullable(states.get(new Key(userId, cardId)));
    }

    @Override
    public void save(ReviewState state) {
        var key = new Key(state.userId(), state.cardId());
        var stored = states.get(key);
        if (!Objects.equals(stored == null ? null : stored.version(), state.version())) {
            throw new ConflictException("review_state_changed", "Thẻ vừa được ôn ở nơi khác");
        }
        long next = state.version() == null ? 0 : state.version() + 1;
        states.put(key, ReviewState.restore(state.userId(), state.cardId(), state.box(), state.dueAt(), next));
    }

    @Override
    public List<DueCard> dueCards(UUID userId, UUID deckId, Instant now) {
        return listByDeck(deckId).stream()
                .filter(c -> find(userId, c.id()).map(s -> s.isDue(now)).orElse(true))
                .map(c -> new DueCard(c, find(userId, c.id()).map(ReviewState::box).orElse(ReviewState.FIRST_BOX)))
                .toList();
    }
}
