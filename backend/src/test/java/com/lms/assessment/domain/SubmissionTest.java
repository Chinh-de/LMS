package com.lms.assessment.domain;

import com.lms.shared.kernel.ConflictException;
import com.lms.shared.kernel.DomainException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SubmissionTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant DUE = NOW.plusSeconds(3600);

    private final UUID grader = UUID.randomUUID();
    private final Submission submission = Submission.empty(UUID.randomUUID(), UUID.randomUUID(),
            UUID.randomUUID());

    private void submit(String text, Instant at) {
        submission.submit(text, List.of(), DUE, at);
    }

    private static void assertCode(Runnable action, String code) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(DomainException.class,
                e -> assertThat(e.code()).isEqualTo(code));
    }

    @Test
    void canBeResubmittedUntilTheDeadline() {
        submit("bản 1", NOW);
        submit("bản 2", DUE);

        assertThat(submission.text()).isEqualTo("bản 2");
        assertCode(() -> submit("muộn", DUE.plusSeconds(1)), "deadline_passed");
    }

    @Test
    void needsTextOrAFile() {
        assertCode(() -> submit("  ", NOW), "empty_submission");
    }

    @Test
    void aGradedSubmissionCannotChange() {
        submit("bài", NOW);
        submission.grade(8, "Tốt", grader, 10, NOW);

        assertThatThrownBy(() -> submit("sửa", NOW)).isInstanceOf(ConflictException.class);
    }

    @Test
    void theScoreMustFitTheAssignmentAndNeedsSubmittedWork() {
        assertCode(() -> submission.grade(5, "", grader, 10, NOW), "nothing_submitted");
        submit("bài", NOW);

        assertCode(() -> submission.grade(11, "", grader, 10, NOW), "invalid_grade");
        assertCode(() -> submission.grade(-1, "", grader, 10, NOW), "invalid_grade");
    }

    @Test
    void undoRestoresThePreviousGradeOnceAndKeepsTheHistory() {
        submit("bài", NOW);
        submission.grade(6, "Lần đầu", grader, 10, NOW);
        submission.grade(9, "Chấm nhầm", grader, 10, NOW);

        submission.undoLastGrade(grader, NOW);

        assertThat(submission.grade()).get().extracting(GradeEntry::score, GradeEntry::comment)
                .containsExactly(6, "Lần đầu");
        assertThat(submission.history()).hasSize(3);
        assertCode(() -> submission.undoLastGrade(grader, NOW), "nothing_to_undo");
    }

    @Test
    void undoingTheOnlyGradeReopensTheSubmission() {
        submit("bài", NOW);
        submission.grade(6, "", grader, 10, NOW);

        submission.undoLastGrade(grader, NOW);

        assertThat(submission.grade()).isEmpty();
        submit("sửa lại", NOW);
    }
}
