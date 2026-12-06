package com.lms.application.usecase.flashcard;

import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReviewCardUseCaseTest {

    private final FlashcardFixture f = new FlashcardFixture();
    private final ManageDecks manage = f.manageDecks();
    private final ReviewCard review = f.reviewCard();
    private final UUID cardId;

    {
        var deck = manage.createDeck(f.instructor, f.courseId, "Bộ thẻ");
        cardId = manage.addCard(f.instructor, deck.id(), "apple", "quả táo").id();
    }

    // Luật 4: nhớ lên một hộp, quên về hộp 1

    @Test
    void rememberedCardMovesUpAndIsScheduled() {
        var result = review.execute(f.student, cardId, true);

        assertThat(result.box()).isEqualTo(2);
        assertThat(result.dueAt()).isEqualTo(FlashcardFixture.NOW.plus(Duration.ofDays(2)));
        assertThat(f.store.find(f.student, cardId).orElseThrow().box()).isEqualTo(2);
    }

    @Test
    void forgottenCardStaysInFirstBox() {
        var result = review.execute(f.student, cardId, false);

        assertThat(result.box()).isEqualTo(1);
        assertThat(result.dueAt()).isEqualTo(FlashcardFixture.NOW.plus(Duration.ofDays(1)));
    }

    // Luật 5: chỉ ghi kết quả cho thẻ đến hạn; lịch ôn của riêng từng người

    @Test
    void cardNotDueIsRejected() {
        review.execute(f.student, cardId, true);

        assertThatThrownBy(() -> review.execute(f.student, cardId, true))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("card_not_due");
        assertThat(f.store.find(f.student, cardId).orElseThrow().box()).isEqualTo(2);
    }

    @Test
    void scheduleBelongsToEachPerson() {
        review.execute(f.student, cardId, true);

        var other = review.execute(f.assistant, cardId, false);

        assertThat(other.box()).isEqualTo(1);
        assertThat(f.store.find(f.student, cardId).orElseThrow().box()).isEqualTo(2);
    }

    // Luật 3: người đang học hoặc thành viên khóa

    @Test
    void instructorCanAlsoReview() {
        assertThat(review.execute(f.instructor, cardId, true).box()).isEqualTo(2);
    }

    @Test
    void outsiderCannotReview() {
        assertThatThrownBy(() -> review.execute(f.outsider, cardId, true))
                .isInstanceOf(ForbiddenException.class)
                .extracting("code").isEqualTo("not_course_participant");
        assertThat(f.store.find(f.outsider, cardId)).isEmpty();
    }

    @Test
    void unknownCardIsNotFound() {
        assertThatThrownBy(() -> review.execute(f.student, UUID.randomUUID(), true))
                .isInstanceOf(NotFoundException.class)
                .extracting("code").isEqualTo("card_not_found");
    }
}
