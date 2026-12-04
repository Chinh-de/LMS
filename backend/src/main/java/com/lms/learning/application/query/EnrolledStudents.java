package com.lms.learning.application.query;

import com.lms.assessment.contracts.CourseStudents;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.learning.application.port.out.EnrollmentRepository;
import com.lms.media.contracts.MediaContributorPolicy;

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
    public boolean isStudent(UUID userId, UUID courseId) {
        return outlines.findPublished(courseId).isPresent() && enrollments.exists(userId, courseId);
    }

    @Override
    public boolean canContribute(UUID userId, UUID courseId) {
        return isStudent(userId, courseId);
    }
}
