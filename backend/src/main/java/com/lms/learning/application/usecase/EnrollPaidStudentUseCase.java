package com.lms.learning.application.usecase;

import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.IdempotentConsumer;
import com.lms.shared.application.UnitOfWork;

import java.time.Clock;

/** Thanh toán xong thì ghi danh, không hỏi mã lớp: tiền đã trả nên không còn điều kiện nào để từ chối. */
public class EnrollPaidStudentUseCase implements EnrollPaidStudent {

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

    @Override
    public void execute(Command command) {
        unitOfWork.execute(() -> {
            consumer.runOnce(command.eventId(), "learning.enroll-paid-student", () -> {
                if (!enrollments.exists(command.studentId(), command.courseId())) {
                    Admission.admit(command.studentId(), command.courseId(), enrollments, publisher, clock);
                }
            });
            return null;
        });
    }
}
