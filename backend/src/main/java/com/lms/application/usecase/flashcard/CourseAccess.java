package com.lms.application.usecase.flashcard;

import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.api.course.CourseRole;
import com.lms.application.api.learning.CourseParticipants;
import com.lms.kernel.ForbiddenException;

import java.util.UUID;

/** Quyền theo khóa của flashcard: giảng viên quản lý; người đang học và thành viên khóa được xem. */
public final class CourseAccess {

    private final CourseMembershipQuery memberships;
    private final CourseParticipants participants;

    public CourseAccess(CourseMembershipQuery memberships, CourseParticipants participants) {
        this.memberships = memberships;
        this.participants = participants;
    }

    public void requireManager(UUID actorId, UUID courseId) {
        if (memberships.roleOf(actorId, courseId).filter(r -> r == CourseRole.INSTRUCTOR).isEmpty()) {
            throw new ForbiddenException("not_course_manager", "Chỉ giảng viên của khóa được soạn bộ thẻ");
        }
    }

    public void requireViewer(UUID actorId, UUID courseId) {
        if (memberships.roleOf(actorId, courseId).isEmpty()
                && !participants.studentIds(courseId).contains(actorId)) {
            throw new ForbiddenException("not_course_participant", "Chỉ người học hoặc dạy khóa được xem bộ thẻ");
        }
    }
}
