package com.lms.application.api.course;

import java.util.Optional;
import java.util.UUID;

public interface CourseOutlineQuery {

    /** Rỗng nếu khóa không tồn tại hoặc chưa xuất bản. */
    Optional<CourseOutline> findPublished(UUID courseId);
}
