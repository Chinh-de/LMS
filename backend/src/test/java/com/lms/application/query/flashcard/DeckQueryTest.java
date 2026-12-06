package com.lms.application.query.flashcard;

import com.lms.application.usecase.flashcard.FlashcardFixture;
import com.lms.application.usecase.flashcard.ManageDecks;
import com.lms.application.usecase.flashcard.ReviewCard;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Luật 3: người đang học hoặc thành viên khóa mới xem được bộ thẻ. Luật 4: thẻ chưa ôn là đến hạn. */
class DeckQueryTest {

    private final FlashcardFixture f = new FlashcardFixture();
    private final ManageDecks manage = f.manageDecks();
    private final ReviewCard review = f.reviewCard();

    private ViewDecks viewAt(Duration later) {
        return new DeckQuery(f.store, f.store, f.store, f.access,
                Clock.fixed(FlashcardFixture.NOW.plus(later), ZoneOffset.UTC));
    }

    private final ViewDecks view = viewAt(Duration.ZERO);

    @Test
    void participantsListDecksWithCardAndDueCount() {
        var deck = manage.createDeck(f.instructor, f.courseId, "Bộ thẻ");
        manage.addCard(f.instructor, deck.id(), "a", "b");
        manage.addCard(f.instructor, deck.id(), "c", "d");

        for (var actor : new UUID[] {f.instructor, f.assistant, f.student}) {
            assertThat(view.decks(actor, f.courseId))
                    .containsExactly(new ViewDecks.DeckItem(deck.id(), "Bộ thẻ", 2, 2));
        }
    }

    @Test
    void participantsReadCardsInOrder() {
        var deck = manage.createDeck(f.instructor, f.courseId, "Bộ thẻ");
        var first = manage.addCard(f.instructor, deck.id(), "apple", "quả táo");
        var second = manage.addCard(f.instructor, deck.id(), "pear", "quả lê");

        assertThat(view.cards(f.student, deck.id())).containsExactly(
                new ViewDecks.CardItem(first.id(), "apple", "quả táo"),
                new ViewDecks.CardItem(second.id(), "pear", "quả lê"));
    }

    @Test
    void reviewedCardLeavesDueListUntilItsDueTime() {
        var deck = manage.createDeck(f.instructor, f.courseId, "Bộ thẻ");
        var first = manage.addCard(f.instructor, deck.id(), "apple", "quả táo");
        var second = manage.addCard(f.instructor, deck.id(), "pear", "quả lê");
        review.execute(f.student, first.id(), true);

        assertThat(view.due(f.student, deck.id()))
                .containsExactly(new ViewDecks.DueItem(second.id(), "pear", "quả lê", 1));
        assertThat(view.decks(f.student, f.courseId)).extracting(ViewDecks.DeckItem::dueCount).containsExactly(1);
        assertThat(viewAt(Duration.ofDays(2)).due(f.student, deck.id()))
                .containsExactly(new ViewDecks.DueItem(first.id(), "apple", "quả táo", 2),
                        new ViewDecks.DueItem(second.id(), "pear", "quả lê", 1));
    }

    @Test
    void dueListIsPersonal() {
        var deck = manage.createDeck(f.instructor, f.courseId, "Bộ thẻ");
        var card = manage.addCard(f.instructor, deck.id(), "apple", "quả táo");
        review.execute(f.student, card.id(), true);

        assertThat(view.due(f.assistant, deck.id())).extracting(ViewDecks.DueItem::id).containsExactly(card.id());
        assertThat(view.due(f.student, deck.id())).isEmpty();
    }

    @Test
    void outsiderCannotListDecksOrReadCards() {
        var deck = manage.createDeck(f.instructor, f.courseId, "Bộ thẻ");
        manage.addCard(f.instructor, deck.id(), "a", "b");

        assertThatThrownBy(() -> view.decks(f.outsider, f.courseId))
                .isInstanceOf(ForbiddenException.class)
                .extracting("code").isEqualTo("not_course_participant");
        assertThatThrownBy(() -> view.cards(f.outsider, deck.id()))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> view.due(f.outsider, deck.id()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void unknownDeckIsNotFound() {
        assertThatThrownBy(() -> view.cards(f.student, UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class)
                .extracting("code").isEqualTo("deck_not_found");
        assertThatThrownBy(() -> view.due(f.student, UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class);
    }
}
