package com.lms.application.api.course;

import java.util.Set;
import java.util.UUID;

public interface CourseAssetUsageQuery {

    record LessonUsage(UUID courseId, UUID lessonId) {}

    /** Bài còn hiệu lực của khóa đã xuất bản đang dùng file này, kể cả làm tài liệu đính kèm. */
    Set<LessonUsage> publishedLessonsUsing(UUID assetId);
}
