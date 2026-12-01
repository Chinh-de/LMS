package com.lms.learning.domain.enrollment;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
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

        enrollment.completeLesson(lessonId, 4, clock);
        enrollment.completeLesson(lessonId, 4, clock);

        assertThat(enrollment.progressPercent(4)).isEqualTo(25);
        assertThat(enrollment.pullEvents()).containsExactly(
                new LessonCompletedInEnrollment(lessonId, 25, clock.instant()));
    }

    @Test
    void enrollingRegistersAnEvent() {
        assertThat(enrolled().pullEvents()).containsExactly(new EnrolledInCourse(clock.instant()));
    }

    @Test
    void progressNeverExceedsOneHundredAndHandlesEmptyCourse() {
        var enrollment = enrolled();
        enrollment.completeLesson(UUID.randomUUID(), 1, clock);
        enrollment.completeLesson(UUID.randomUUID(), 1, clock);

        assertThat(enrollment.progressPercent(1)).isEqualTo(100);
        assertThat(enrollment.progressPercent(0)).isZero();
    }
}
