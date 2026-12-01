package com.lms.course.contracts;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CourseSummaryQuery {

    record CourseSummary(UUID courseId, String title, boolean published) {}

    /** Khóa không tồn tại thì không có trong kết quả. */
    List<CourseSummary> summaries(Collection<UUID> courseIds);
}
