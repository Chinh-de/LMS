package com.lms.application.usecase.flashcard;

import com.lms.application.port.flashcard.CardRepository;
import com.lms.application.port.flashcard.DeckRepository;
import com.lms.application.port.flashcard.ReviewStateRepository;
import com.lms.application.shared.UnitOfWork;
import com.lms.domain.flashcard.ReviewState;
import com.lms.kernel.NotFoundException;

import java.time.Clock;
import java.util.UUID;

/** Hai lần ôn cùng lúc một thẻ: lần sau bị chặn bởi version của lịch ôn. */
public class ReviewCardUseCase implements ReviewCard {

    private final DeckRepository decks;
    private final CardRepository cards;
    private final ReviewStateRepository states;
    private final CourseAccess access;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public ReviewCardUseCase(DeckRepository decks, CardRepository cards, ReviewStateRepository states,
                             CourseAccess access, UnitOfWork unitOfWork, Clock clock) {
        this.decks = decks;
        this.cards = cards;
        this.states = states;
        this.access = access;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public Result execute(UUID actorId, UUID cardId, boolean remembered) {
        return unitOfWork.execute(() -> {
            var card = cards.findCard(cardId)
                    .orElseThrow(() -> new NotFoundException("card_not_found", "Không tìm thấy thẻ"));
            var deck = decks.findById(card.deckId())
                    .orElseThrow(() -> new NotFoundException("card_not_found", "Không tìm thấy thẻ"));
            access.requireViewer(actorId, deck.courseId());
            var now = clock.instant();
            var state = states.find(actorId, cardId).orElseGet(() -> ReviewState.unreviewed(actorId, cardId, now));
            state.record(remembered, now);
            states.save(state);
            return new Result(state.box(), state.dueAt());
        });
    }
}
