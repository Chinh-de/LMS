package com.lms.learning.application.query;

import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import java.time.Instant;
import java.util.UUID;

/** Các khóa học viên đang học. */
public interface ListMyEnrollments {

    /** {@code published} bằng false: giảng viên đang ẩn khóa. */
    record Item(UUID enrollmentId, UUID courseId, String title, boolean published,
                int progressPercent, boolean completed, Instant lastActivityAt) {}

    PageResult<Item> execute(UUID studentId, PageQuery page);
}
