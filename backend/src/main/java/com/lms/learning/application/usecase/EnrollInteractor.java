package com.lms.learning.application.usecase;

import com.lms.course.contracts.CourseEnrollmentPolicy;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.learning.application.port.in.EnrollInputBoundary;
import com.lms.learning.application.port.in.EnrollOutputBoundary;
import com.lms.learning.application.port.in.EnrollRequestData;
import com.lms.learning.application.port.in.EnrollResponseData;
import com.lms.learning.application.port.out.EnrollmentRepository;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.ConflictException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;
import com.lms.shared.kernel.Permission;
import com.lms.identity.contracts.UserPermissions;
import com.lms.course.contracts.CourseMembershipQuery;

import com.lms.payment.contracts.CoursePurchases;

import java.time.Clock;
import java.util.UUID;

public class EnrollInteractor implements EnrollInputBoundary {

    private final EnrollmentRepository enrollments;
    private final CourseOutlineQuery outlines;
    private final CourseEnrollmentPolicy policy;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;
    private final UserPermissions permissions;
    private final CourseMembershipQuery memberships;
    private final CoursePurchases purchases;

    public EnrollInteractor(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                         CourseEnrollmentPolicy policy, UnitOfWork unitOfWork,
                         EventPublisher publisher, Clock clock,
                         UserPermissions permissions, CourseMembershipQuery memberships,
                         CoursePurchases purchases) {
        this.purchases = purchases;
        this.permissions = permissions;
        this.memberships = memberships;
        this.policy = policy;
        this.enrollments = enrollments;
        this.outlines = outlines;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public void execute(EnrollRequestData command, EnrollOutputBoundary output) {
        UUID enrollmentId = unitOfWork.execute(() -> {
            if (!permissions.allows(command.studentId(), Permission.COURSE_ENROLL)) {
                throw new ForbiddenException("student_required", "Chỉ tài khoản học viên được đăng ký học");
            }
            if (memberships.roleOf(command.studentId(), command.courseId()).isPresent()) {
                throw new ForbiddenException("course_staff", "Bạn đang phụ trách khóa này nên không đăng ký học");
            }
            if (outlines.findPublished(command.courseId()).isEmpty()) {
                throw new NotFoundException("course_not_found", "Không tìm thấy khóa học");
            }
            if (enrollments.exists(command.studentId(), command.courseId())) {
                throw new ConflictException("already_enrolled", "Bạn đã đăng ký khóa này");
            }
            boolean priced = purchases.requiresPayment(command.courseId());
            boolean paid = priced && purchases.hasPaid(command.studentId(), command.courseId());
            if (priced && !paid) {
                throw new ForbiddenException("payment_required", "Khóa học này cần thanh toán trước khi học");
            }
            // Đã trả tiền thì mã lớp không còn là điều kiện, giống đường ghi danh sau thanh toán
            if (!paid && !policy.admits(command.courseId(), command.code())) {
                throw new ForbiddenException("invalid_enrollment_code", "Mã lớp không đúng");
            }
            return Admission.admit(command.studentId(), command.courseId(), enrollments, publisher, clock);
        });
        // Trình bày sau khi transaction đã commit
        output.present(new EnrollResponseData(enrollmentId));
    }
}
