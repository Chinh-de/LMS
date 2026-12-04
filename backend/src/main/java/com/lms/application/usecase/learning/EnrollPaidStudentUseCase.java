package com.lms.application.usecase.learning;

import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.IdempotentConsumer;
import com.lms.application.shared.UnitOfWork;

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
