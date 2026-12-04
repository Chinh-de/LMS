package com.lms.application.usecase.learning;

import com.lms.application.api.course.CourseOutline;
import com.lms.application.api.course.CourseOutlineQuery;
import com.lms.application.api.course.LessonRef;
import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.domain.learning.enrollment.Enrollment;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;

import java.time.Instant;
import java.util.UUID;

/** Lượt học và một bài đang mở của nó: phần chung của các use case ghi tiến độ. */
record OpenLesson(Enrollment enrollment, CourseOutline outline, LessonRef lesson) {

    static OpenLesson load(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                           UUID studentId, UUID enrollmentId, UUID lessonId, Instant now) {
        var enrollment = enrollments.findById(enrollmentId)
                .orElseThrow(() -> new NotFoundException("enrollment_not_found", "Không tìm thấy lượt học"));
        if (!enrollment.belongsTo(studentId)) {
            throw new ForbiddenException("not_your_enrollment", "Đây không phải lượt học của bạn");
        }
        var outline = outlines.findPublished(enrollment.courseId())
                .orElseThrow(() -> new NotFoundException("course_not_found", "Khóa học không khả dụng"));
        CoursePath.requireOpen(enrollment, outline, lessonId, now);
        var lesson = outline.lessons().stream()
                .filter(l -> l.lessonId().equals(lessonId)).findFirst().orElseThrow();
        return new OpenLesson(enrollment, outline, lesson);
    }
}
