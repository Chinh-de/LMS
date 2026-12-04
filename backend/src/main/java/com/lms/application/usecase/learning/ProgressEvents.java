package com.lms.application.usecase.learning;

import com.lms.application.event.learning.CourseCompleted;
import com.lms.application.event.learning.LessonCompleted;
import com.lms.domain.learning.enrollment.CourseCompletedInEnrollment;
import com.lms.domain.learning.enrollment.Enrollment;
import com.lms.domain.learning.enrollment.LessonCompletedInEnrollment;
import com.lms.application.shared.EventPublisher;
import com.lms.kernel.IntegrationEvent;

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
