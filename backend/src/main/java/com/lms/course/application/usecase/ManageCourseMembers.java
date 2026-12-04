package com.lms.course.application.usecase;

import com.lms.course.contracts.CourseRole;
import java.util.List;
import java.util.UUID;

/** Giảng viên quản lý thành viên của khóa. */
public interface ManageCourseMembers {

    record MemberView(UUID userId, String email, String displayName, CourseRole role) {}

    void assign(UUID actorId, UUID courseId, String email, CourseRole role);

    void remove(UUID actorId, UUID courseId, UUID userId);

    List<MemberView> list(UUID actorId, UUID courseId);
}
