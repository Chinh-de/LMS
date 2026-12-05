package com.lms.application.port.course;

import com.lms.application.api.course.CourseAssetUsageQuery.LessonUsage;

import java.util.Set;
import java.util.UUID;

public interface AssetUsage {

    Set<LessonUsage> publishedLessonsUsing(UUID assetId);

    boolean isStaffOfACourseUsing(UUID userId, UUID assetId);

    /** Mã nằm trong nội dung của một bài học chưa xóa, ở bất kỳ khóa nào. */
    boolean isInAnyLessonContent(UUID id);
}
