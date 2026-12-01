package com.lms.learning.domain.enrollment;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LearningPathRulesTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC);
    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();
    private final UUID third = UUID.randomUUID();

    private Enrollment enrolled() {
        return Enrollment.enroll(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), clock);
    }

    private List<LessonStep> path() {
        return List.of(new LessonStep(first, null), new LessonStep(second, null), new LessonStep(third, null));
    }

    @Test
    void lessonsOpenOneAfterAnother() {
        var enrollment = enrolled();

        assertThat(enrollment.lockOf(first, path(), clock.instant())).isEmpty();
        assertThat(enrollment.lockOf(second, path(), clock.instant()))
                .contains(LockReason.PREVIOUS_NOT_COMPLETED);

        enrollment.completeLesson(first, Set.of(first, second, third), clock);

        assertThat(enrollment.lockOf(second, path(), clock.instant())).isEmpty();
        assertThat(enrollment.lockOf(third, path(), clock.instant()))
                .contains(LockReason.PREVIOUS_NOT_COMPLETED);
    }

    @Test
    void aLessonStaysLockedUntilItsOpeningTime() {
        var path = List.of(new LessonStep(first, clock.instant().plusSeconds(60)));

        assertThat(enrolled().lockOf(first, path, clock.instant())).contains(LockReason.NOT_YET_OPEN);
        assertThat(enrolled().lockOf(first, path, clock.instant().plusSeconds(60))).isEmpty();
    }

    @Test
    void completedLessonsStayOpenWhenTheTeacherInsertsANewOneBefore() {
        var enrollment = enrolled();
        enrollment.completeLesson(first, Set.of(first, second, third), clock);
        enrollment.completeLesson(second, Set.of(first, second, third), clock);
        var inserted = UUID.randomUUID();
        var path = List.of(new LessonStep(first, null), new LessonStep(inserted, null),
                new LessonStep(second, null));

        assertThat(enrollment.lockOf(second, path, clock.instant())).isEmpty();
        assertThat(enrollment.lockOf(inserted, path, clock.instant())).isEmpty();
    }

    @Test
    void aFinishedCourseStaysAtOneHundredPercentWhenLessonsAreAdded() {
        var enrollment = enrolled();
        enrollment.completeLesson(first, Set.of(first), clock);

        assertThat(enrollment.completedAt()).contains(clock.instant());
        assertThat(enrollment.progressPercent(Set.of(first, second, third))).isEqualTo(100);
        assertThat(enrollment.lockOf(third, path(), clock.instant())).isEmpty();
    }

    @Test
    void removingTheLastUnfinishedLessonFinishesTheCourseOnce() {
        var enrollment = enrolled();
        enrollment.completeLesson(first, Set.of(first, second), clock);
        assertThat(enrollment.completedAt()).isEmpty();

        assertThat(enrollment.refreshCompletion(Set.of(first), clock)).isTrue();
        assertThat(enrollment.refreshCompletion(Set.of(first), clock)).isFalse();
        assertThat(enrolled().refreshCompletion(Set.of(), clock)).isFalse();
    }
}
