package com.lms.course.application.usecase;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.domain.Course;
import com.lms.shared.application.UnitOfWork;

import java.util.UUID;

public class CreateCourseUseCase {

    public record Command(UUID actorId, String title) {}

    private final CourseRepository courses;
    private final UnitOfWork unitOfWork;

    public CreateCourseUseCase(CourseRepository courses, UnitOfWork unitOfWork) {
        this.courses = courses;
        this.unitOfWork = unitOfWork;
    }

    public UUID execute(Command command) {
        return unitOfWork.execute(() -> {
            var course = Course.create(UUID.randomUUID(), command.title().strip(), command.actorId());
            courses.save(course);
            return course.id();
        });
    }
}
