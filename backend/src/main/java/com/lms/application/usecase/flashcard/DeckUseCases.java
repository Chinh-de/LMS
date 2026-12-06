package com.lms.application.usecase.flashcard;

import com.lms.application.port.flashcard.CardRepository;
import com.lms.application.port.flashcard.DeckRepository;
import com.lms.application.shared.UnitOfWork;
import com.lms.domain.flashcard.Card;
import com.lms.domain.flashcard.Deck;
import com.lms.kernel.NotFoundException;

import java.time.Clock;
import java.util.UUID;

public class DeckUseCases implements ManageDecks {

    private final DeckRepository decks;
    private final CardRepository cards;
    private final CourseAccess access;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public DeckUseCases(DeckRepository decks, CardRepository cards, CourseAccess access, UnitOfWork unitOfWork,
                        Clock clock) {
        this.decks = decks;
        this.cards = cards;
        this.access = access;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public DeckView createDeck(UUID actorId, UUID courseId, String title) {
        access.requireManager(actorId, courseId);
        var deck = Deck.create(courseId, title, clock.instant());
        unitOfWork.execute(() -> {
            decks.add(deck);
            return null;
        });
        return view(deck, 0);
    }

    @Override
    public DeckView renameDeck(UUID actorId, UUID deckId, String title) {
        return unitOfWork.execute(() -> {
            var deck = managedDeck(actorId, deckId);
            deck.rename(title);
            decks.save(deck);
            return view(deck, cards.countByDeck(deckId));
        });
    }

    @Override
    public void deleteDeck(UUID actorId, UUID deckId) {
        unitOfWork.execute(() -> {
            managedDeck(actorId, deckId);
            decks.deleteDeck(deckId);
            return null;
        });
    }

    @Override
    public CardView addCard(UUID actorId, UUID deckId, String front, String back) {
        return unitOfWork.execute(() -> {
            var deck = decks.findForUpdate(deckId).orElseThrow(DeckUseCases::deckNotFound);
            access.requireManager(actorId, deck.courseId());
            deck.requireRoomForCard(cards.countByDeck(deckId));
            var card = Card.create(deckId, front, back, cards.nextPosition(deckId));
            cards.add(card);
            return view(card);
        });
    }

    @Override
    public CardView editCard(UUID actorId, UUID cardId, String front, String back) {
        return unitOfWork.execute(() -> {
            var card = managedCard(actorId, cardId);
            card.revise(front, back);
            cards.save(card);
            return view(card);
        });
    }

    @Override
    public void deleteCard(UUID actorId, UUID cardId) {
        unitOfWork.execute(() -> {
            managedCard(actorId, cardId);
            cards.deleteCard(cardId);
            return null;
        });
    }

    private Deck managedDeck(UUID actorId, UUID deckId) {
        var deck = decks.findById(deckId).orElseThrow(DeckUseCases::deckNotFound);
        access.requireManager(actorId, deck.courseId());
        return deck;
    }

    private Card managedCard(UUID actorId, UUID cardId) {
        var card = cards.findCard(cardId)
                .orElseThrow(() -> new NotFoundException("card_not_found", "Không tìm thấy thẻ"));
        managedDeck(actorId, card.deckId());
        return card;
    }

    private static NotFoundException deckNotFound() {
        return new NotFoundException("deck_not_found", "Không tìm thấy bộ thẻ");
    }

    private static DeckView view(Deck deck, int cardCount) {
        return new DeckView(deck.id(), deck.courseId(), deck.title(), cardCount);
    }

    private static CardView view(Card card) {
        return new CardView(card.id(), card.deckId(), card.front(), card.back());
    }
}
