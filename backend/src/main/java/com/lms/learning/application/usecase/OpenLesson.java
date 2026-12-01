package com.lms.learning.application.usecase;

import com.lms.course.contracts.CourseOutline;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.course.contracts.LessonRef;
import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.learning.contracts.LessonCompleted;
import com.lms.learning.domain.enrollment.Enrollment;
import com.lms.learning.domain.enrollment.LessonCompletedInEnrollment;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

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

    /** Gọi trong transaction đã lưu lượt học. */
    void publishCompletions(EventPublisher publisher) {
        var events = enrollment.pullEvents().stream()
                .filter(LessonCompletedInEnrollment.class::isInstance)
                .map(LessonCompletedInEnrollment.class::cast)
                .map(event -> new LessonCompleted(UUID.randomUUID(), event.occurredAt(), enrollment.id(),
                        enrollment.studentId(), enrollment.courseId(), event.lessonId(),
                        event.progressPercent()))
                .toList();
        if (!events.isEmpty()) {
            publisher.publish(events);
        }
    }
}
