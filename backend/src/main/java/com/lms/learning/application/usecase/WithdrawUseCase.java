package com.lms.learning.application.usecase;

import com.lms.learning.application.port.out.EnrollmentRepository;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import java.time.Clock;
import java.util.UUID;

public class WithdrawUseCase {

    private final EnrollmentRepository enrollments;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public WithdrawUseCase(EnrollmentRepository enrollments, UnitOfWork unitOfWork, Clock clock) {
        this.enrollments = enrollments;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    public void execute(UUID studentId, UUID enrollmentId) {
        unitOfWork.execute(() -> {
            var enrollment = enrollments.findById(enrollmentId)
                    .orElseThrow(() -> new NotFoundException("enrollment_not_found", "Không tìm thấy lượt học"));
            if (!enrollment.belongsTo(studentId)) {
                throw new ForbiddenException("not_your_enrollment", "Đây không phải lượt học của bạn");
            }
            enrollment.withdraw(clock);
            enrollments.save(enrollment);
            return null;
        });
    }
}
