package com.lms.domain.learning.enrollment;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EnrollmentTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC);

    private Enrollment enrolled() {
        return Enrollment.enroll(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), clock);
    }

    @Test
    void completingTwiceKeepsProgressAndEmitsOneEvent() {
        var enrollment = enrolled();
        enrollment.pullEvents();
        var lessonId = UUID.randomUUID();
        var course = Set.of(lessonId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

        enrollment.completeLesson(lessonId, course, clock);
        enrollment.completeLesson(lessonId, course, clock);

        assertThat(enrollment.progressPercent(course)).isEqualTo(25);
        assertThat(enrollment.pullEvents()).containsExactly(
                new LessonCompletedInEnrollment(lessonId, 25, clock.instant()));
    }

    @Test
    void enrollingRegistersAnEvent() {
        assertThat(enrolled().pullEvents()).containsExactly(new EnrolledInCourse(clock.instant()));
    }

    @Test
    void removedLessonsNoLongerCountTowardsProgress() {
        var enrollment = enrolled();
        var removed = UUID.randomUUID();
        var kept = UUID.randomUUID();
        enrollment.completeLesson(removed, Set.of(removed, kept), clock);

        assertThat(enrollment.progressPercent(Set.of(kept, UUID.randomUUID()))).isZero();
        assertThat(enrollment.progressPercent(Set.of())).isZero();
    }

    @Test
    void progressFromCountsRoundsDownAndKeepsCompletedCoursesFull() {
        assertThat(Enrollment.progressPercent(false, 1, 3)).isEqualTo(33);
        assertThat(Enrollment.progressPercent(false, 0, 0)).isZero();
        assertThat(Enrollment.progressPercent(true, 0, 0)).isEqualTo(100);
        assertThat(Enrollment.progressPercent(true, 1, 4)).isEqualTo(100);
    }
}
