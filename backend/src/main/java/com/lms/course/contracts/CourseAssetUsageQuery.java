package com.lms.course.contracts;

import java.util.Set;
import java.util.UUID;

public interface CourseAssetUsageQuery {

    /** Các khóa đã xuất bản có bài còn hiệu lực dùng file này, kể cả làm tài liệu đính kèm. */
    Set<UUID> publishedCoursesUsing(UUID assetId);
}
