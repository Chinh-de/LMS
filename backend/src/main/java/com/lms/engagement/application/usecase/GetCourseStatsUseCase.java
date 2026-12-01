package com.lms.engagement.application.usecase;

import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.engagement.application.port.CourseStatsStore;
import com.lms.shared.kernel.ForbiddenException;

import java.util.UUID;

public class GetCourseStatsUseCase {

    private final CourseStatsStore stats;
    private final CourseMembershipQuery memberships;

    public GetCourseStatsUseCase(CourseStatsStore stats, CourseMembershipQuery memberships) {
        this.stats = stats;
        this.memberships = memberships;
    }

    public CourseStatsStore.CourseStats execute(UUID actorId, UUID courseId) {
        if (memberships.roleOf(actorId, courseId).isEmpty()) {
            throw new ForbiddenException("not_course_staff", "Chỉ giảng viên và trợ giảng của khóa được xem");
        }
        return stats.find(courseId);
    }
}
