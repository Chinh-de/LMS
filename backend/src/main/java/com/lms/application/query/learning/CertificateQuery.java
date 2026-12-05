package com.lms.application.query.learning;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.port.learning.CertificateRenderer;
import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.domain.learning.enrollment.Enrollment;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Chứng chỉ được tạo mỗi lần tải, không lưu file: dữ liệu nguồn đã đủ. Mã chứng chỉ là mã lượt học. */
public class CertificateQuery implements DownloadCertificate, VerifyCertificate {

    private final EnrollmentRepository enrollments;
    private final CourseSummaryQuery courses;
    private final UserDirectory users;
    private final CertificateRenderer renderer;

    public CertificateQuery(EnrollmentRepository enrollments, CourseSummaryQuery courses,
                            UserDirectory users, CertificateRenderer renderer) {
        this.enrollments = enrollments;
        this.courses = courses;
        this.users = users;
        this.renderer = renderer;
    }

    @Override
    public byte[] execute(UUID studentId, UUID enrollmentId) {
        var enrollment = enrollments.findById(enrollmentId)
                .orElseThrow(() -> new NotFoundException("enrollment_not_found", "Không tìm thấy lượt học"));
        if (!enrollment.belongsTo(studentId)) {
            throw new ForbiddenException("not_your_enrollment", "Đây không phải lượt học của bạn");
        }
        var certificate = certificateOf(enrollment)
                .orElseThrow(() -> new DomainException("course_not_completed",
                        "Chứng chỉ chỉ cấp khi đã hoàn thành khóa học"));
        return renderer.render(certificate);
    }

    @Override
    public Optional<Result> verify(UUID code) {
        return enrollments.findById(code).flatMap(this::certificateOf)
                .map(c -> new Result(c.studentName(), c.courseTitle(), c.completedAt()));
    }

    /** Rỗng khi lượt học chưa hoàn thành. */
    private Optional<CertificateRenderer.Certificate> certificateOf(Enrollment enrollment) {
        return enrollment.completedAt().map(completedAt -> {
            var student = users.findByIds(List.of(enrollment.studentId())).stream().findFirst()
                    .orElseThrow(() -> new NotFoundException("user_not_found", "Không tìm thấy người dùng"));
            var course = courses.summaries(List.of(enrollment.courseId())).stream().findFirst()
                    .orElseThrow(() -> new NotFoundException("course_not_found", "Không tìm thấy khóa học"));
            return new CertificateRenderer.Certificate(enrollment.id(), student.displayName(), course.title(),
                    completedAt);
        });
    }
}
