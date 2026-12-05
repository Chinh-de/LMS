package com.lms.domain.review;

import com.lms.kernel.DomainException;

import java.time.Instant;
import java.util.UUID;

/** Đánh giá khóa học của một học viên. */
public record CourseReview(
        UUID id,
        UUID courseId,
        UUID userId,
        int rating,
        String comment,
        boolean hidden,
        Instant createdAt,
        Instant updatedAt,
        long version
) {

    private static final int MIN_RATING = 1;
    private static final int MAX_RATING = 5;
    private static final int MAX_COMMENT = 2000;

    public static CourseReview submit(UUID courseId, UUID userId, int rating, String comment, Instant now) {
        return new CourseReview(UUID.randomUUID(), courseId, userId, validateRating(rating),
                normalizeComment(comment), false, now, now, 0L);
    }

    /** Ghi đè nội dung đánh giá; giữ nguyên trạng thái ẩn nếu đã bị kiểm duyệt ẩn. */
    public CourseReview revise(int rating, String comment, Instant now) {
        return new CourseReview(id, courseId, userId, validateRating(rating),
                normalizeComment(comment), hidden, createdAt, now, version);
    }

    public CourseReview withHidden(boolean hidden) {
        return new CourseReview(id, courseId, userId, rating, comment, hidden, createdAt, updatedAt, version);
    }

    private static int validateRating(int rating) {
        if (rating < MIN_RATING || rating > MAX_RATING) {
            throw new DomainException("invalid_rating", "Số sao phải từ 1 đến 5");
        }
        return rating;
    }

    private static String normalizeComment(String comment) {
        if (comment == null) return null;
        var trimmed = comment.strip();
        if (trimmed.isEmpty()) return null;
        if (trimmed.length() > MAX_COMMENT) {
            throw new DomainException("invalid_comment", "Nhận xét tối đa " + MAX_COMMENT + " ký tự");
        }
        return trimmed;
    }
}
