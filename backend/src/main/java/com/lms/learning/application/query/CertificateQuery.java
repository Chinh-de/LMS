package com.lms.learning.application.query;

import com.lms.course.contracts.CourseSummaryQuery;
import com.lms.identity.contracts.UserDirectory;
import com.lms.learning.application.port.CertificateRenderer;
import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import java.util.List;
import java.util.UUID;

/** Chứng chỉ được tạo mỗi lần tải, không lưu file: dữ liệu nguồn đã đủ. Mã chứng chỉ là mã lượt học. */
public class CertificateQuery implements DownloadCertificate {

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
        var completedAt = enrollment.completedAt()
                .orElseThrow(() -> new DomainException("course_not_completed",
                        "Chứng chỉ chỉ cấp khi đã hoàn thành khóa học"));
        var student = users.findByIds(List.of(studentId)).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("user_not_found", "Không tìm thấy người dùng"));
        var course = courses.summaries(List.of(enrollment.courseId())).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("course_not_found", "Không tìm thấy khóa học"));
        return renderer.render(new CertificateRenderer.Certificate(
                enrollment.id(), student.displayName(), course.title(), completedAt));
    }
}
