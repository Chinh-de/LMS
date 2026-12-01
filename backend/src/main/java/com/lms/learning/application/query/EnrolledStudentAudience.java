package com.lms.learning.application.query;

import com.lms.course.contracts.CourseAssetUsageQuery;
import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.media.contracts.MediaAudience;

import java.util.UUID;

public class EnrolledStudentAudience implements MediaAudience {

    private final EnrollmentRepository enrollments;
    private final CourseAssetUsageQuery usage;

    public EnrolledStudentAudience(EnrollmentRepository enrollments, CourseAssetUsageQuery usage) {
        this.enrollments = enrollments;
        this.usage = usage;
    }

    @Override
    public boolean canWatch(UUID userId, UUID assetId, UUID owningCourseId) {
        // Xét mọi khóa đang dùng file, vì khóa nhân bản dùng lại file của khóa gốc
        return usage.publishedCoursesUsing(assetId).stream()
                .anyMatch(courseId -> enrollments.exists(userId, courseId));
    }
}
