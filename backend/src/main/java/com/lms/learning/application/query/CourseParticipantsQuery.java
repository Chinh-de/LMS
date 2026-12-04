package com.lms.learning.application.query;

import java.util.Set;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.learning.application.port.out.EnrollmentRepository;
import com.lms.learning.application.usecase.CoursePath;
import com.lms.learning.contracts.CourseParticipants;

import java.time.Clock;
import java.time.Instant;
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
    public List<StudentProgress> progress(UUID courseId) {
        var lessonIds = outlines.findPublished(courseId).map(CoursePath::lessonIds).orElse(Set.of());
        return enrollments.findByCourse(courseId).stream()
                .map(e -> new StudentProgress(e.studentId(), e.progressPercent(lessonIds),
                        e.completedAt().isPresent()))
                .toList();
    }

    @Override
    public List<Instant> enrollmentDates(UUID courseId) {
        return enrollments.findByCourse(courseId).stream().map(e -> e.enrolledAt()).toList();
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
