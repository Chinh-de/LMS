package com.lms.course.application.usecase;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.contracts.CourseRole;
import com.lms.course.domain.Course;
import com.lms.course.domain.MemberRole;
import com.lms.identity.contracts.UserDirectory;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.NotFoundException;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.Permission;
import com.lms.identity.contracts.UserPermissions;

import java.util.List;
import java.util.UUID;

public class CourseMemberUseCases implements ManageCourseMembers {

    private final CourseRepository courses;
    private final UnitOfWork unitOfWork;
    private final UserDirectory directory;

    private final UserPermissions permissions;

    public CourseMemberUseCases(CourseRepository courses, UnitOfWork unitOfWork, UserDirectory directory,
                                UserPermissions permissions) {
        this.permissions = permissions;
        this.courses = courses;
        this.unitOfWork = unitOfWork;
        this.directory = directory;
    }

    @Override
    public void assign(UUID actorId, UUID courseId, String email, CourseRole courseRole) {
        var role = MemberRole.valueOf(courseRole.name());
        unitOfWork.execute(() -> {
            // Kiểm tra quyền trước, để người ngoài không dò được email nào tồn tại
            var course = Courses.loadForInstructor(courses, courseId, actorId);
            var user = directory.findActiveByEmail(email)
                    .orElseThrow(() -> new NotFoundException("user_not_found", "Không tìm thấy người dùng"));
            requireSuitableAccount(user.id(), role);
            course.assignMember(user.id(), role);
            courses.save(course);
            return null;
        });
    }

    /** Giảng viên phải là tài khoản giảng viên; trợ giảng là học viên hoặc giảng viên, không phải admin. */
    private void requireSuitableAccount(UUID userId, MemberRole role) {
        boolean teaches = permissions.allows(userId, Permission.COURSE_CREATE);
        boolean suitable = teaches
                || role == MemberRole.ASSISTANT && permissions.allows(userId, Permission.COURSE_ENROLL);
        if (!suitable) {
            throw new DomainException("unsuitable_account", role == MemberRole.INSTRUCTOR
                    ? "Chỉ tài khoản giảng viên được làm giảng viên của khóa"
                    : "Tài khoản này không thể làm trợ giảng");
        }
    }

    @Override
    public void remove(UUID actorId, UUID courseId, UUID userId) {
        unitOfWork.execute(() -> {
            var course = Courses.loadForInstructor(courses, courseId, actorId);
            course.removeMember(userId);
            courses.save(course);
            return null;
        });
    }

    @Override
    public List<MemberView> list(UUID actorId, UUID courseId) {
        var course = Courses.loadForInstructor(courses, courseId, actorId);
        return directory.findByIds(course.members().keySet()).stream()
                .map(u -> new MemberView(u.id(), u.email(), u.displayName(),
                        CourseRole.valueOf(course.members().get(u.id()).name())))
                .toList();
    }
}
