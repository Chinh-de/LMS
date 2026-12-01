package com.lms.assessment.domain;

import com.lms.shared.kernel.ConflictException;
import com.lms.shared.kernel.DomainException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AttemptTest {

    private static final Instant START = Instant.parse("2026-12-01T00:00:00Z");

    private final PaperQuestion single = new PaperQuestion(UUID.randomUUID(), QuestionType.SINGLE_CHOICE,
            "Một", List.of(new Option("A", true), new Option("B", false)), List.of());
    private final PaperQuestion multiple = new PaperQuestion(UUID.randomUUID(), QuestionType.MULTIPLE_CHOICE,
            "Nhiều", List.of(new Option("A", true), new Option("B", true), new Option("C", false)), List.of());
    private final PaperQuestion written = new PaperQuestion(UUID.randomUUID(), QuestionType.SHORT_ANSWER,
            "Điền", List.of(), List.of("Model View Controller"));

    private Attempt attempt() {
        return Attempt.start(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), 1,
                List.of(single, multiple, written), START, Duration.ofMinutes(10));
    }

    private static Answer choose(Integer... options) {
        return new Answer(List.of(options), null);
    }

    private static Instant minutes(int value) {
        return START.plus(Duration.ofMinutes(value));
    }

    @Test
    void aStaleAutosaveNeverOverwritesANewerOne() {
        var attempt = attempt();
        attempt.save(2, Map.of(single.questionId(), choose(0)), minutes(1));

        attempt.save(1, Map.of(single.questionId(), choose(1)), minutes(2));
        attempt.save(2, Map.of(single.questionId(), choose(1)), minutes(2));

        assertThat(attempt.revision()).isEqualTo(2);
        assertThat(attempt.answers().get(single.questionId()).selected()).containsExactly(0);
    }

    @Test
    void savingIsRefusedAfterTheDeadlinePlusGracePeriod() {
        var attempt = attempt();
        attempt.save(1, Map.of(), minutes(10).plusSeconds(5));

        assertThatThrownBy(() -> attempt.save(2, Map.of(), minutes(10).plusSeconds(6)))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo("deadline_passed"));
    }

    @Test
    void answersMustMatchThePaper() {
        var attempt = attempt();

        assertThatThrownBy(() -> attempt.save(1, Map.of(UUID.randomUUID(), choose(0)), START))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> attempt.save(1, Map.of(single.questionId(), choose(5)), START))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void submittingTwiceKeepsTheFirstResult() {
        var attempt = attempt();
        attempt.save(1, Map.of(single.questionId(), choose(0)), minutes(1));

        assertThat(attempt.submit(ScoringMode.ALL_OR_NOTHING.strategy(), minutes(2))).isTrue();
        var score = attempt.scorePercent();
        assertThat(attempt.submit(ScoringMode.PARTIAL.strategy(), minutes(3))).isFalse();

        assertThat(attempt.scorePercent()).isEqualTo(score);
        assertThat(attempt.submittedAt()).contains(minutes(2));
        assertThatThrownBy(() -> attempt.save(2, Map.of(), minutes(3)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void aLateSubmissionIsRecordedAtTheDeadline() {
        var attempt = attempt();

        attempt.submit(ScoringMode.ALL_OR_NOTHING.strategy(), minutes(60));

        assertThat(attempt.submittedAt()).contains(minutes(10));
    }

    @Test
    void allOrNothingGivesNoCreditForAPartialAnswer() {
        var attempt = attempt();
        attempt.save(1, Map.of(
                single.questionId(), choose(0),
                multiple.questionId(), choose(0),
                written.questionId(), new Answer(List.of(), "  model   view controller ")), START);

        attempt.submit(ScoringMode.ALL_OR_NOTHING.strategy(), START);

        assertThat(attempt.scorePercent()).contains(66);
    }

    @Test
    void partialCreditRewardsRightChoicesAndPenalisesWrongOnes() {
        var half = attempt();
        half.save(1, Map.of(multiple.questionId(), choose(0)), START);
        half.submit(ScoringMode.PARTIAL.strategy(), START);
        var guessAll = attempt();
        guessAll.save(1, Map.of(multiple.questionId(), choose(0, 1, 2)), START);
        guessAll.submit(ScoringMode.PARTIAL.strategy(), START);

        assertThat(half.scorePercent()).contains(16);
        assertThat(guessAll.scorePercent()).contains(16);
    }
}
