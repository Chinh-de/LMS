package com.lms.course.application.usecase;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.domain.Course;
import com.lms.shared.application.UnitOfWork;

import java.util.UUID;
import java.util.function.Consumer;

/** Xuất bản và ẩn khóa. */
public class CourseVisibilityUseCases implements ChangeCourseVisibility {

    private final CourseRepository courses;
    private final UnitOfWork unitOfWork;
    private final OutlineChanges changes;

    public CourseVisibilityUseCases(CourseRepository courses, UnitOfWork unitOfWork, OutlineChanges changes) {
        this.courses = courses;
        this.unitOfWork = unitOfWork;
        this.changes = changes;
    }

    @Override
    public void publish(UUID actorId, UUID courseId) {
        change(actorId, courseId, Course::publish);
    }

    @Override
    public void unpublish(UUID actorId, UUID courseId) {
        change(actorId, courseId, Course::unpublish);
    }

    private void change(UUID actorId, UUID courseId, Consumer<Course> modification) {
        unitOfWork.execute(() -> {
            var course = Courses.loadForInstructor(courses, courseId, actorId);
            modification.accept(course);
            courses.save(course);
            changes.announce(courseId);
            return null;
        });
    }
}
