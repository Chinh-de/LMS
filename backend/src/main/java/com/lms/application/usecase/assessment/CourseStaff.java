package com.lms.application.usecase.assessment;

import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.api.course.CourseRole;
import com.lms.kernel.ForbiddenException;

import java.util.UUID;

/** Kiểm tra quyền theo khóa, dùng chung cho các use case của giảng viên. */
final class CourseStaff {

    private final CourseMembershipQuery memberships;

    CourseStaff(CourseMembershipQuery memberships) {
        this.memberships = memberships;
    }

    void requireInstructor(UUID actorId, UUID courseId) {
        if (memberships.roleOf(actorId, courseId).filter(r -> r == CourseRole.INSTRUCTOR).isEmpty()) {
            throw new ForbiddenException("not_instructor", "Chỉ giảng viên của khóa được thực hiện");
        }
    }

    void requireStaff(UUID actorId, UUID courseId) {
        if (memberships.roleOf(actorId, courseId).isEmpty()) {
            throw new ForbiddenException("not_course_staff", "Chỉ giảng viên và trợ giảng của khóa được xem");
        }
    }
}
