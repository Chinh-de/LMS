package com.lms.review;

import com.lms.domain.review.CourseReview;
import com.lms.domain.review.RatingSummary;
import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourseReviewTest {

    private static final Instant T1 = Instant.parse("2026-12-05T10:00:00Z");
    private static final Instant T2 = Instant.parse("2026-12-05T11:00:00Z");

    @Test
    void rejectsRatingOutsideOneToFive() {
        var courseId = UUID.randomUUID();
        var userId = UUID.randomUUID();

        assertThatThrownBy(() -> CourseReview.submit(courseId, userId, 0, "ok", T1))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> CourseReview.submit(courseId, userId, 6, "ok", T1))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void rejectsCommentLongerThan2000CharsAndNormalizesBlank() {
        var courseId = UUID.randomUUID();
        var userId = UUID.randomUUID();

        assertThatThrownBy(() -> CourseReview.submit(courseId, userId, 5, "a".repeat(2001), T1))
                .isInstanceOf(DomainException.class);

        var review = CourseReview.submit(courseId, userId, 5, "   ", T1);
        assertThat(review.comment()).isNull();
    }

    @Test
    void revisingHiddenReviewKeepsHiddenAndIdentity() {
        var original = CourseReview.submit(UUID.randomUUID(), UUID.randomUUID(), 4, "Hay", T1)
                .withHidden(true);

        var revised = original.revise(5, "  Rất hay  ", T2);

        assertThat(revised.id()).isEqualTo(original.id());
        assertThat(revised.createdAt()).isEqualTo(T1);
        assertThat(revised.updatedAt()).isEqualTo(T2);
        assertThat(revised.rating()).isEqualTo(5);
        assertThat(revised.comment()).isEqualTo("Rất hay");
        assertThat(revised.hidden()).isTrue();
    }

    @Test
    void ratingSummaryRoundsToOneDecimalPlace() {
        assertThat(RatingSummary.of(0, 0)).isEqualTo(new RatingSummary(0.0, 0));
        assertThat(RatingSummary.of(4.6666, 3)).isEqualTo(new RatingSummary(4.7, 3));
        assertThat(RatingSummary.of(4.24, 5)).isEqualTo(new RatingSummary(4.2, 5));
    }
}
