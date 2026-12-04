package com.lms.engagement.application.usecase;

import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.course.contracts.CourseRole;
import com.lms.engagement.application.port.CourseStatsStore;
import com.lms.shared.kernel.ForbiddenException;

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
