package com.lms.application.usecase.review;

import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.time.Instant;
import java.util.UUID;

/** Kiểm duyệt viên xem toàn bộ đánh giá và ẩn/hiện đánh giá vi phạm. */
public interface ModerateReviews {

    record ModerationItem(UUID id, UUID courseId, String courseTitle, String authorName,
                          int rating, String comment, boolean hidden, Instant updatedAt) {}

    PageResult<ModerationItem> list(UUID actorId, PageQuery page);

    ModerationItem setHidden(UUID actorId, UUID reviewId, boolean hidden);
}
