package com.lms.learning.application.usecase;

import com.lms.learning.contracts.CourseCompleted;
import com.lms.learning.contracts.LessonCompleted;
import com.lms.learning.domain.enrollment.CourseCompletedInEnrollment;
import com.lms.learning.domain.enrollment.Enrollment;
import com.lms.learning.domain.enrollment.LessonCompletedInEnrollment;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.kernel.IntegrationEvent;

import java.util.ArrayList;
import java.util.UUID;

/** Đổi domain event về tiến độ thành integration event. */
final class ProgressEvents {

    private ProgressEvents() {
    }

    /** Gọi trong transaction đã lưu lượt học. */
    static void publish(Enrollment enrollment, EventPublisher publisher) {
        var events = new ArrayList<IntegrationEvent>();
        for (var event : enrollment.pullEvents()) {
            if (event instanceof LessonCompletedInEnrollment lesson) {
                events.add(new LessonCompleted(UUID.randomUUID(), lesson.occurredAt(), enrollment.id(),
                        enrollment.studentId(), enrollment.courseId(), lesson.lessonId(),
                        lesson.progressPercent()));
            } else if (event instanceof CourseCompletedInEnrollment course) {
                events.add(new CourseCompleted(UUID.randomUUID(), course.occurredAt(), enrollment.id(),
                        enrollment.studentId(), enrollment.courseId()));
            }
        }
        if (!events.isEmpty()) {
            publisher.publish(events);
        }
    }
}
