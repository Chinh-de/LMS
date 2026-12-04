package com.lms.learning.application.query;

import com.lms.assessment.contracts.QuizAccessPolicy;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.course.contracts.LessonContentQuery;
import com.lms.learning.application.port.out.EnrollmentRepository;
import com.lms.learning.application.usecase.CoursePath;
import com.lms.learning.application.usecase.QuizLessons;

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
