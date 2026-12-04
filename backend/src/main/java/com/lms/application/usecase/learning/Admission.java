package com.lms.application.usecase.learning;

import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.application.event.learning.StudentEnrolled;
import com.lms.domain.learning.enrollment.EnrolledInCourse;
import com.lms.domain.learning.enrollment.Enrollment;
import com.lms.application.shared.EventPublisher;

import java.time.Clock;
import java.util.UUID;

/** Đưa một học viên vào khóa sau khi bên gọi đã quyết định họ được vào. Phải chạy trong transaction. */
final class Admission {

    private Admission() {
    }

    static UUID admit(UUID studentId, UUID courseId, EnrollmentRepository enrollments,
                      EventPublisher publisher, Clock clock) {
        var returning = enrollments.findWithdrawn(studentId, courseId);
        if (returning.isPresent()) {
            // Không phát lại StudentEnrolled để số liệu không đếm một người hai lần
            returning.get().rejoin(clock);
            enrollments.save(returning.get());
            return returning.get().id();
        }
        var enrollment = Enrollment.enroll(UUID.randomUUID(), studentId, courseId, clock);
        enrollments.add(enrollment);
        publisher.publish(enrollment.pullEvents().stream()
                .filter(EnrolledInCourse.class::isInstance)
                .map(EnrolledInCourse.class::cast)
                .map(event -> new StudentEnrolled(UUID.randomUUID(), event.occurredAt(), studentId, courseId))
                .toList());
        return enrollment.id();
    }
}
