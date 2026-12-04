package com.lms.application.query.learning;

import com.lms.application.api.course.CourseAssetUsageQuery;
import com.lms.application.api.course.CourseAssetUsageQuery.LessonUsage;
import com.lms.application.api.course.CourseOutlineQuery;
import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.application.usecase.learning.CoursePath;
import com.lms.application.api.media.MediaAudience;

import java.time.Clock;
import java.util.UUID;

/** Học viên xem được file khi nó nằm trong ít nhất một bài đang mở với họ. */
public class EnrolledStudentAudience implements MediaAudience {

    private final EnrollmentRepository enrollments;
    private final CourseAssetUsageQuery usage;
    private final CourseOutlineQuery outlines;
    private final Clock clock;

    public EnrolledStudentAudience(EnrollmentRepository enrollments, CourseAssetUsageQuery usage,
                                   CourseOutlineQuery outlines, Clock clock) {
        this.enrollments = enrollments;
        this.usage = usage;
        this.outlines = outlines;
        this.clock = clock;
    }

    @Override
    public boolean canWatch(UUID userId, UUID assetId, UUID owningCourseId) {
        // Xét mọi khóa đang dùng file, vì khóa nhân bản dùng lại file của khóa gốc
        return usage.publishedLessonsUsing(assetId).stream().anyMatch(use -> isOpenTo(userId, use));
    }

    private boolean isOpenTo(UUID userId, LessonUsage use) {
        return enrollments.findByStudentAndCourse(userId, use.courseId())
                .flatMap(enrollment -> outlines.findPublished(use.courseId())
                        .map(outline -> enrollment
                                .lockOf(use.lessonId(), CoursePath.steps(outline), clock.instant())
                                .isEmpty()))
                .orElse(false);
    }
}
