package com.lms.learning.application.port;

import com.lms.learning.domain.enrollment.Enrollment;

import java.util.Optional;
import java.util.UUID;

public interface EnrollmentRepository {

    Optional<Enrollment> findById(UUID id);

    boolean exists(UUID studentId, UUID courseId);

    /** Ném ConflictException nếu học viên đã đăng ký khóa này, kể cả khi hai request đến cùng lúc. */
    void add(Enrollment enrollment);

    /** Thất bại nếu phiên bản đã đổi kể từ lúc đọc. */
    void save(Enrollment enrollment);
}
