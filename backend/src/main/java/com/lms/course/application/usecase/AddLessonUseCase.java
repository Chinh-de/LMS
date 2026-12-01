package com.lms.course.application.usecase;

import com.lms.course.application.port.CourseRepository;
import com.lms.shared.application.UnitOfWork;

import java.util.UUID;

public class AddLessonUseCase {

    public record Command(UUID actorId, UUID courseId, String title) {}

    private final CourseRepository courses;
    private final UnitOfWork unitOfWork;

    public AddLessonUseCase(CourseRepository courses, UnitOfWork unitOfWork) {
        this.courses = courses;
        this.unitOfWork = unitOfWork;
    }

    public UUID execute(Command command) {
        return unitOfWork.execute(() -> {
            var course = Courses.loadForInstructor(courses, command.courseId(), command.actorId());
            var lessonId = UUID.randomUUID();
            course.addLesson(lessonId, command.title().strip());
            courses.save(course);
            return lessonId;
        });
    }
}
