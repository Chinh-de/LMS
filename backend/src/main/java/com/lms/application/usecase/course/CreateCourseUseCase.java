package com.lms.application.usecase.course;

import com.lms.application.port.course.CourseRepository;
import com.lms.domain.course.Course;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.Permission;

import java.util.UUID;

public class CreateCourseUseCase implements CreateCourse {

    private final CourseRepository courses;
    private final UnitOfWork unitOfWork;

    private final UserPermissions permissions;

    public CreateCourseUseCase(CourseRepository courses, UnitOfWork unitOfWork, UserPermissions permissions) {
        this.permissions = permissions;
        this.courses = courses;
        this.unitOfWork = unitOfWork;
    }

    @Override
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
