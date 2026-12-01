package com.lms.course.application.usecase;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.domain.Course;
import com.lms.course.domain.MemberRole;
import com.lms.identity.contracts.UserDirectory;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.NotFoundException;

import java.util.List;
import java.util.UUID;

public class CourseMemberUseCases {

    public record MemberView(UUID userId, String email, String displayName, MemberRole role) {}

    private final CourseRepository courses;
    private final UnitOfWork unitOfWork;
    private final UserDirectory directory;

    public CourseMemberUseCases(CourseRepository courses, UnitOfWork unitOfWork, UserDirectory directory) {
        this.courses = courses;
        this.unitOfWork = unitOfWork;
        this.directory = directory;
    }

    public void assign(UUID actorId, UUID courseId, String email, MemberRole role) {
        unitOfWork.execute(() -> {
            // Kiểm tra quyền trước, để người ngoài không dò được email nào tồn tại
            var course = Courses.loadForInstructor(courses, courseId, actorId);
            var user = directory.findActiveByEmail(email)
                    .orElseThrow(() -> new NotFoundException("user_not_found", "Không tìm thấy người dùng"));
            course.assignMember(user.id(), role);
            courses.save(course);
            return null;
        });
    }

    public void remove(UUID actorId, UUID courseId, UUID userId) {
        unitOfWork.execute(() -> {
            var course = Courses.loadForInstructor(courses, courseId, actorId);
            course.removeMember(userId);
            courses.save(course);
            return null;
        });
    }

    public List<MemberView> list(UUID actorId, UUID courseId) {
        var course = Courses.load(courses, courseId);
        course.requireStaff(actorId);
        return directory.findByIds(course.members().keySet()).stream()
                .map(u -> new MemberView(u.id(), u.email(), u.displayName(),
                        course.members().get(u.id())))
                .toList();
    }
}
