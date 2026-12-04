package com.lms.application.usecase.engagement;

import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.api.course.CourseRole;
import com.lms.application.port.engagement.CourseStatsStore;
import com.lms.kernel.ForbiddenException;

import java.util.UUID;

public class GetCourseStatsUseCase implements GetCourseStats {

    private final CourseStatsStore stats;
    private final CourseMembershipQuery memberships;

    public GetCourseStatsUseCase(CourseStatsStore stats, CourseMembershipQuery memberships) {
        this.stats = stats;
        this.memberships = memberships;
    }

    @Override
    public Result execute(UUID actorId, UUID courseId) {
        if (memberships.roleOf(actorId, courseId).filter(CourseRole.INSTRUCTOR::equals).isEmpty()) {
            throw new ForbiddenException("not_instructor", "Chỉ giảng viên của khóa được xem");
        }
        var found = stats.find(courseId);
        return new Result(found.studentCount(), found.completedLessonCount());
    }
}
