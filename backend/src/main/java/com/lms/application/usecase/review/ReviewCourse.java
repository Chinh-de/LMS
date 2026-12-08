package com.lms.application.usecase.review;

import java.time.Instant;
import java.util.UUID;

/** Học viên xem, gửi/cập nhật hoặc xóa đánh giá của mình cho một khóa. */
public interface ReviewCourse {

    record ReviewItem(UUID id, UUID courseId, String authorName, int rating, String comment, Instant updatedAt) {}

    ReviewItem submit(UUID actorId, UUID courseId, int rating, String comment);

    ReviewItem mine(UUID actorId, UUID courseId);

    void deleteMine(UUID actorId, UUID courseId);
}
