package com.lms.learning.application.query;

import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.learning.application.usecase.CoursePath;
import com.lms.learning.contracts.CourseParticipants;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class CourseParticipantsQuery implements CourseParticipants {

    private final EnrollmentRepository enrollments;
    private final CourseOutlineQuery outlines;
    private final Clock clock;

    public CourseParticipantsQuery(EnrollmentRepository enrollments, CourseOutlineQuery outlines, Clock clock) {
        this.enrollments = enrollments;
        this.outlines = outlines;
        this.clock = clock;
    }

    @Override
    public List<UUID> studentIds(UUID courseId) {
        return enrollments.studentIds(courseId);
    }

    @Override
    public boolean canOpenLesson(UUID userId, UUID courseId, UUID lessonId) {
        var outline = outlines.findPublished(courseId)
                .filter(o -> CoursePath.lessonIds(o).contains(lessonId));
        return outline.isPresent() && enrollments.findByStudentAndCourse(userId, courseId)
                .map(e -> e.lockOf(lessonId, CoursePath.steps(outline.get()), clock.instant()).isEmpty())
                .orElse(false);
    }
}
