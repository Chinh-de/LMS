package com.lms.learning.application.usecase;

import com.lms.course.contracts.CourseEnrollmentPolicy;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.learning.contracts.StudentEnrolled;
import com.lms.learning.domain.enrollment.EnrolledInCourse;
import com.lms.learning.domain.enrollment.Enrollment;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.ConflictException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;
import com.lms.shared.kernel.Permission;
import com.lms.identity.contracts.UserPermissions;
import com.lms.course.contracts.CourseMembershipQuery;

import java.time.Clock;
import java.util.UUID;

public class EnrollUseCase {

    public record Command(UUID studentId, UUID courseId, String code) {}

    private final EnrollmentRepository enrollments;
    private final CourseOutlineQuery outlines;
    private final CourseEnrollmentPolicy policy;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;
    private final UserPermissions permissions;
    private final CourseMembershipQuery memberships;

    public EnrollUseCase(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                         CourseEnrollmentPolicy policy, UnitOfWork unitOfWork,
                         EventPublisher publisher, Clock clock,
                         UserPermissions permissions, CourseMembershipQuery memberships) {
        this.permissions = permissions;
        this.memberships = memberships;
        this.policy = policy;
        this.enrollments = enrollments;
        this.outlines = outlines;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    public UUID execute(Command command) {
        return unitOfWork.execute(() -> {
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
            if (!policy.admits(command.courseId(), command.code())) {
                throw new ForbiddenException("invalid_enrollment_code", "Mã lớp không đúng");
            }
            var returning = enrollments.findWithdrawn(command.studentId(), command.courseId());
            if (returning.isPresent()) {
                // Không phát lại StudentEnrolled để số liệu không đếm một người hai lần
                returning.get().rejoin(clock);
                enrollments.save(returning.get());
                return returning.get().id();
            }
            var enrollment = Enrollment.enroll(
                    UUID.randomUUID(), command.studentId(), command.courseId(), clock);
            enrollments.add(enrollment);
            publisher.publish(enrollment.pullEvents().stream()
                    .filter(EnrolledInCourse.class::isInstance)
                    .map(EnrolledInCourse.class::cast)
                    .map(event -> new StudentEnrolled(UUID.randomUUID(), event.occurredAt(),
                            enrollment.studentId(), enrollment.courseId()))
                    .toList());
            return enrollment.id();
        });
    }
}
