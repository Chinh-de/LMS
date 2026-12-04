package com.lms.learning.application.usecase;

import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import java.time.Clock;

public class WithdrawUseCase implements Withdraw {

    private final EnrollmentRepository enrollments;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public WithdrawUseCase(EnrollmentRepository enrollments, UnitOfWork unitOfWork, Clock clock) {
        this.enrollments = enrollments;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public void execute(Command command) {
        unitOfWork.execute(() -> {
            var enrollment = enrollments.findById(command.enrollmentId())
                    .orElseThrow(() -> new NotFoundException("enrollment_not_found", "Không tìm thấy lượt học"));
            if (!enrollment.belongsTo(command.studentId())) {
                throw new ForbiddenException("not_your_enrollment", "Đây không phải lượt học của bạn");
            }
            enrollment.withdraw(clock);
            enrollments.save(enrollment);
            return null;
        });
    }
}
