package com.lms.course.application.usecase;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.domain.Course;
import com.lms.identity.contracts.UserPermissions;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.Permission;

import java.util.UUID;

public class CreateCourseUseCase {

    public record Command(UUID actorId, String title) {}

    private final CourseRepository courses;
    private final UnitOfWork unitOfWork;

    private final UserPermissions permissions;

    public CreateCourseUseCase(CourseRepository courses, UnitOfWork unitOfWork, UserPermissions permissions) {
        this.permissions = permissions;
        this.courses = courses;
        this.unitOfWork = unitOfWork;
    }

    public UUID execute(Command command) {
        return unitOfWork.execute(() -> {
            if (!permissions.allows(command.actorId(), Permission.COURSE_CREATE)) {
                throw new ForbiddenException("instructor_required", "Chỉ tài khoản giảng viên được tạo khóa");
            }
            var course = Course.create(UUID.randomUUID(), command.title().strip(), command.actorId());
            courses.save(course);
            return course.id();
        });
    }
}
