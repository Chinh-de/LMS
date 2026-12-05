package com.lms.application.query.learning;

import com.lms.application.api.assessment.CourseStudents;
import com.lms.application.api.course.CourseOutlineQuery;
import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.application.api.media.MediaContributorPolicy;

import java.util.List;
import java.util.UUID;

/** Trả lời "ai đang học khóa này" cho assessment (nộp bài) và media (tải file bài nộp). */
public class EnrolledStudents implements CourseStudents, MediaContributorPolicy {

    private final EnrollmentRepository enrollments;
    private final CourseOutlineQuery outlines;

    public EnrolledStudents(EnrollmentRepository enrollments, CourseOutlineQuery outlines) {
        this.enrollments = enrollments;
        this.outlines = outlines;
    }

    @Override
    public List<UUID> studentIds(UUID courseId) {
        return enrollments.studentIds(courseId);
    }

    @Override
    public boolean isStudent(UUID userId, UUID courseId) {
        return outlines.findPublished(courseId).isPresent() && enrollments.exists(userId, courseId);
    }

    @Override
    public boolean canContribute(UUID userId, UUID courseId) {
        return isStudent(userId, courseId);
    }
}
