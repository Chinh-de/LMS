package com.lms.learning.application.usecase;

import com.lms.learning.application.port.out.EnrollmentRepository;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.IdempotentConsumer;
import com.lms.shared.application.UnitOfWork;

import java.time.Clock;
import java.util.UUID;

/** Thanh toán xong thì ghi danh, không hỏi mã lớp: tiền đã trả nên không còn điều kiện nào để từ chối. */
public class EnrollPaidStudentUseCase {

    private final EnrollmentRepository enrollments;
    private final IdempotentConsumer consumer;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public EnrollPaidStudentUseCase(EnrollmentRepository enrollments, IdempotentConsumer consumer,
                                    UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        this.enrollments = enrollments;
        this.consumer = consumer;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    public void execute(UUID eventId, UUID studentId, UUID courseId) {
        unitOfWork.execute(() -> {
            consumer.runOnce(eventId, "learning.enroll-paid-student", () -> {
                if (!enrollments.exists(studentId, courseId)) {
                    Admission.admit(studentId, courseId, enrollments, publisher, clock);
                }
            });
            return null;
        });
    }
}
