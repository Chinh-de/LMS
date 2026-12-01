package com.lms.course.application.usecase;

import com.lms.course.application.port.CourseRepository;
import com.lms.shared.application.UnitOfWork;

import java.util.UUID;

public class PublishCourseUseCase {

    public record Command(UUID actorId, UUID courseId) {}

    private final CourseRepository courses;
    private final UnitOfWork unitOfWork;

    public PublishCourseUseCase(CourseRepository courses, UnitOfWork unitOfWork) {
        this.courses = courses;
        this.unitOfWork = unitOfWork;
    }

    public void execute(Command command) {
        unitOfWork.execute(() -> {
            var course = Courses.loadForInstructor(courses, command.courseId(), command.actorId());
            course.publish();
            courses.save(course);
            return null;
        });
    }
}
