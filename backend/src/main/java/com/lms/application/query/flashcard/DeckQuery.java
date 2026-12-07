package com.lms.application.query.flashcard;

import com.lms.application.port.flashcard.CardRepository;
import com.lms.application.port.flashcard.DeckRepository;
import com.lms.application.port.flashcard.ReviewStateRepository;
import com.lms.application.usecase.flashcard.CourseAccess;
import com.lms.domain.flashcard.Deck;
import com.lms.kernel.NotFoundException;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class DeckQuery implements ViewDecks {

    private final DeckRepository decks;
    private final CardRepository cards;
    private final ReviewStateRepository states;
    private final CourseAccess access;
    private final Clock clock;

    public DeckQuery(DeckRepository decks, CardRepository cards, ReviewStateRepository states, CourseAccess access,
                     Clock clock) {
        this.decks = decks;
        this.cards = cards;
        this.states = states;
        this.access = access;
        this.clock = clock;
    }

    @Override
    public List<DeckItem> decks(UUID actorId, UUID courseId) {
        access.requireViewer(actorId, courseId);
        return decks.listByCourse(courseId, actorId, clock.instant()).stream()
                .map(s -> new DeckItem(s.deck().id(), s.deck().title(), s.cardCount(), s.dueCount()))
                .toList();
    }

    @Override
    public List<CardItem> cards(UUID actorId, UUID deckId) {
        viewableDeck(actorId, deckId);
        return cards.listByDeck(deckId).stream()
                .map(c -> new CardItem(c.id(), c.front(), c.back()))
                .toList();
    }

    @Override
    public List<DueItem> due(UUID actorId, UUID deckId) {
        viewableDeck(actorId, deckId);
        return states.dueCards(actorId, deckId, clock.instant()).stream()
                .map(d -> new DueItem(d.card().id(), d.card().front(), d.card().back(), d.box()))
                .toList();
    }

    private Deck viewableDeck(UUID actorId, UUID deckId) {
        var deck = decks.findById(deckId)
                .orElseThrow(() -> new NotFoundException("deck_not_found", "Không tìm thấy bộ thẻ"));
        access.requireViewer(actorId, deck.courseId());
        return deck;
    }
}
