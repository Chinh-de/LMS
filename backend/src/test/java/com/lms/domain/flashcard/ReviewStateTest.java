package com.lms.domain.flashcard;

import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Luật 4: Leitner 5 hộp, cách 1, 2, 4, 8, 16 ngày. Luật 5: chỉ ghi kết quả cho thẻ đến hạn. */
class ReviewStateTest {

    private static final Instant NOW = Instant.parse("2026-12-06T08:00:00Z");
    private final UUID userId = UUID.randomUUID();
    private final UUID cardId = UUID.randomUUID();

    private ReviewState inBox(int box) {
        return ReviewState.restore(userId, cardId, box, NOW, 3L);
    }

    @Test
    void unreviewedCardIsInFirstBoxAndDue() {
        var state = ReviewState.unreviewed(userId, cardId, NOW);

        assertThat(state.box()).isEqualTo(1);
        assertThat(state.isDue(NOW)).isTrue();
        assertThat(state.version()).isNull();
    }

    @Test
    void rememberingUnreviewedCardMovesItToBoxTwo() {
        var state = ReviewState.unreviewed(userId, cardId, NOW);

        state.record(true, NOW);

        assertThat(state.box()).isEqualTo(2);
        assertThat(state.dueAt()).isEqualTo(NOW.plus(Duration.ofDays(2)));
    }

    @ParameterizedTest
    @CsvSource({"1, 2, 2", "2, 3, 4", "3, 4, 8", "4, 5, 16", "5, 5, 16"})
    void rememberedMovesUpOneBox(int from, int to, int days) {
        var state = inBox(from);

        state.record(true, NOW);

        assertThat(state.box()).isEqualTo(to);
        assertThat(state.dueAt()).isEqualTo(NOW.plus(Duration.ofDays(days)));
    }

    @ParameterizedTest
    @CsvSource({"1", "3", "5"})
    void forgottenGoesBackToBoxOne(int from) {
        var state = inBox(from);

        state.record(false, NOW);

        assertThat(state.box()).isEqualTo(1);
        assertThat(state.dueAt()).isEqualTo(NOW.plus(Duration.ofDays(1)));
    }

    @Test
    void dueExactlyAtDueTime() {
        var state = ReviewState.restore(userId, cardId, 2, NOW, 0L);

        assertThat(state.isDue(NOW.minusSeconds(1))).isFalse();
        assertThat(state.isDue(NOW)).isTrue();
    }

    @Test
    void cardNotYetDueCannotBeReviewed() {
        var state = inBox(2);
        state.record(true, NOW);

        assertThatThrownBy(() -> state.record(true, NOW.plus(Duration.ofDays(1))))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("card_not_due");
        assertThat(state.box()).isEqualTo(3);
    }

    @Test
    void cardCanBeReviewedAgainOnceDue() {
        var state = inBox(1);
        state.record(true, NOW);

        state.record(false, NOW.plus(Duration.ofDays(2)));

        assertThat(state.box()).isEqualTo(1);
    }
}
