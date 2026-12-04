package com.lms.application.query.learning;

import com.lms.application.api.assessment.QuizAccessPolicy;
import com.lms.application.api.course.CourseOutlineQuery;
import com.lms.application.api.course.LessonContentQuery;
import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.application.usecase.learning.CoursePath;
import com.lms.application.usecase.learning.QuizLessons;

import java.time.Clock;
import java.util.UUID;

public class EnrolledStudentQuizAccess implements QuizAccessPolicy {

    private final EnrollmentRepository enrollments;
    private final CourseOutlineQuery outlines;
    private final LessonContentQuery contents;
    private final Clock clock;

    public EnrolledStudentQuizAccess(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                                     LessonContentQuery contents, Clock clock) {
        this.enrollments = enrollments;
        this.outlines = outlines;
        this.contents = contents;
        this.clock = clock;
    }

    @Override
    public boolean canTake(UUID studentId, UUID courseId, UUID quizId) {
        var enrollment = enrollments.findByStudentAndCourse(studentId, courseId);
        var outline = outlines.findPublished(courseId);
        if (enrollment.isEmpty() || outline.isEmpty()) {
            return false;
        }
        var path = CoursePath.steps(outline.get());
        return QuizLessons.using(outline.get(), contents, quizId).stream()
                .anyMatch(lessonId -> enrollment.get().lockOf(lessonId, path, clock.instant()).isEmpty());
    }
}
