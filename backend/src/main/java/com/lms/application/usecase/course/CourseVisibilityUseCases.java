package com.lms.application.usecase.course;

import com.lms.application.port.course.CourseRepository;
import com.lms.application.usecase.course.publication.PublicationCheck;
import com.lms.domain.course.Course;
import com.lms.application.shared.UnitOfWork;

import java.util.UUID;
import java.util.function.Consumer;

/** Xuất bản và ẩn khóa. */
public class CourseVisibilityUseCases implements ChangeCourseVisibility {

    private final CourseRepository courses;
    private final UnitOfWork unitOfWork;
    private final OutlineChanges changes;
    private final PublicationCheck publicationChecks;

    public CourseVisibilityUseCases(CourseRepository courses, UnitOfWork unitOfWork, OutlineChanges changes,
                                    PublicationCheck publicationChecks) {
        this.courses = courses;
        this.unitOfWork = unitOfWork;
        this.changes = changes;
        this.publicationChecks = publicationChecks;
    }

    @Override
    public void publish(UUID actorId, UUID courseId) {
        change(actorId, courseId, course -> {
            publicationChecks.check(course);
            course.publish();
        });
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
