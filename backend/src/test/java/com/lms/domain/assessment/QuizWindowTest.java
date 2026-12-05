package com.lms.domain.assessment;

import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuizWindowTest {

    private static final Instant OPENS = Instant.parse("2026-12-10T08:00:00Z");
    private static final Instant CLOSES = Instant.parse("2026-12-10T10:00:00Z");

    private static Quiz quiz(Instant opensAt, Instant closesAt) {
        return new Quiz(UUID.randomUUID(), UUID.randomUUID(), "Giữa kỳ",
                List.of(new MatrixRow("MVC", Difficulty.EASY, 1)), 60, 1, 50,
                ScoringMode.ALL_OR_NOTHING, GradePolicy.HIGHEST, opensAt, closesAt);
    }

    @Test
    void startingOutsideTheWindowIsRejected() {
        var quiz = quiz(OPENS, CLOSES);

        assertCode(() -> quiz.requireOpen(OPENS.minusSeconds(1)), "quiz_not_open");
        assertCode(() -> quiz.requireOpen(CLOSES.plusSeconds(1)), "quiz_closed");
        // Đúng giờ đóng thì lượt mới không còn chút thời gian nào
        assertCode(() -> quiz.requireOpen(CLOSES), "quiz_closed");
        assertThatCode(() -> quiz.requireOpen(OPENS)).doesNotThrowAnyException();
    }

    @Test
    void anAttemptNeverRunsPastClosingTime() {
        var quiz = quiz(OPENS, CLOSES);

        assertThat(quiz.deadlineFor(OPENS)).isEqualTo(OPENS.plus(Duration.ofMinutes(60)));
        assertThat(quiz.deadlineFor(CLOSES.minusSeconds(600))).isEqualTo(CLOSES);
    }

    @Test
    void withoutAWindowTheQuizIsAlwaysOpen() {
        var quiz = quiz(null, null);

        assertThatCode(() -> quiz.requireOpen(Instant.EPOCH)).doesNotThrowAnyException();
        assertThat(quiz.deadlineFor(OPENS)).isEqualTo(OPENS.plus(Duration.ofMinutes(60)));
    }

    @Test
    void closingMustComeAfterOpening() {
        assertCode(() -> quiz(CLOSES, OPENS), "invalid_quiz");
    }

    private static void assertCode(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.code()).isEqualTo(code));
    }
}
