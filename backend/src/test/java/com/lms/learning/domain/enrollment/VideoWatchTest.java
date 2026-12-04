package com.lms.learning.domain.enrollment;

import com.lms.learning.domain.enrollment.WatchedSegments.Segment;
import com.lms.shared.kernel.DomainException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VideoWatchTest {

    private final Clock clock = Clock.systemUTC();
    private final UUID video = UUID.randomUUID();
    private final Set<UUID> course = Set.of(video, UUID.randomUUID());
    private final Enrollment enrollment =
            Enrollment.enroll(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), clock);

    private void watch(int duration, int position, Segment... segments) {
        enrollment.recordWatch(video, duration, position, List.of(segments), course, clock);
    }

    @Test
    void overlappingAndRepeatedSegmentsCountOnce() {
        var watched = WatchedSegments.NONE.plus(List.of(
                new Segment(10, 30), new Segment(0, 15), new Segment(10, 30),
                new Segment(30, 40), new Segment(50, 60)));

        assertThat(watched.segments()).containsExactly(new Segment(0, 40), new Segment(50, 60));
        assertThat(watched.seconds()).isEqualTo(50);
    }

    @Test
    void skippingToTheEndDoesNotCompleteTheLesson() {
        watch(100, 100, new Segment(95, 100));
        watch(100, 100, new Segment(95, 100));

        assertThat(enrollment.watch(video).orElseThrow().watchedPercent()).isEqualTo(5);
        assertThat(enrollment.hasCompleted(video)).isFalse();
    }

    @Test
    void watchingEightyPercentCompletesTheLessonAndRemembersThePosition() {
        enrollment.pullEvents();
        watch(100, 79, new Segment(0, 79));
        assertThat(enrollment.hasCompleted(video)).isFalse();

        watch(100, 42, new Segment(90, 91));

        assertThat(enrollment.hasCompleted(video)).isTrue();
        assertThat(enrollment.watch(video).orElseThrow().positionSeconds()).isEqualTo(42);
        assertThat(enrollment.pullEvents()).singleElement()
                .isInstanceOf(LessonCompletedInEnrollment.class);
    }

    @Test
    void aShorterDurationReportedLaterCannotInflateThePercentage() {
        watch(1000, 10, new Segment(0, 10));
        watch(12, 10, new Segment(0, 10));

        assertThat(enrollment.watch(video).orElseThrow().watchedPercent()).isEqualTo(1);
    }

    @Test
    void impossibleReportsAreRejected() {
        assertThatThrownBy(() -> watch(0, 0)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> watch(100, 101)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> watch(100, 0, new Segment(0, 101))).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new Segment(5, 5)).isInstanceOf(DomainException.class);
    }
}
