package com.lms.application.query.course;

import com.lms.application.port.course.AssetUsage;
import com.lms.application.port.course.CourseRepository;
import com.lms.application.api.course.CourseAssetUsageQuery;
import com.lms.application.api.media.MediaAudience;

import java.util.Set;
import java.util.UUID;

/** Giảng viên và trợ giảng xem được file của khóa mình, kể cả khi file chưa gắn vào bài. */
public class AssetAudienceQueries implements CourseAssetUsageQuery, MediaAudience {

    private final CourseRepository courses;
    private final AssetUsage usage;

    public AssetAudienceQueries(CourseRepository courses, AssetUsage usage) {
        this.courses = courses;
        this.usage = usage;
    }

    @Override
    public Set<LessonUsage> publishedLessonsUsing(UUID assetId) {
        return usage.publishedLessonsUsing(assetId);
    }

    @Override
    public boolean canWatch(UUID userId, UUID assetId, UUID owningCourseId) {
        return courses.findById(owningCourseId).flatMap(course -> course.roleOf(userId)).isPresent()
                || usage.isStaffOfACourseUsing(userId, assetId);
    }
}
