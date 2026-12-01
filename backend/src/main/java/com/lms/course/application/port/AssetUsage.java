package com.lms.course.application.port;

import com.lms.course.contracts.CourseAssetUsageQuery.LessonUsage;

import java.util.Set;
import java.util.UUID;

public interface AssetUsage {

    Set<LessonUsage> publishedLessonsUsing(UUID assetId);

    boolean isStaffOfACourseUsing(UUID userId, UUID assetId);
}
