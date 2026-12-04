package com.lms.learning.application.port.out;

import com.lms.learning.domain.enrollment.Enrollment;

import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Mọi thao tác đọc bỏ qua lượt đã hủy đăng ký, trừ {@link #findWithdrawn}. */
public interface EnrollmentRepository {

    Optional<Enrollment> findWithdrawn(UUID studentId, UUID courseId);

    Optional<Enrollment> findById(UUID id);

    Optional<Enrollment> findByStudentAndCourse(UUID studentId, UUID courseId);

    /** Hoạt động gần nhất đứng trước. */
    PageResult<Enrollment> findByStudent(UUID studentId, PageQuery page);

    /** Lượt học chưa hoàn thành khóa. */
    List<Enrollment> findUnfinished(UUID courseId);

    List<UUID> studentIds(UUID courseId);

    List<Enrollment> findByCourse(UUID courseId);

    boolean exists(UUID studentId, UUID courseId);

    /** Ném ConflictException nếu học viên đã đăng ký khóa này, kể cả khi hai request đến cùng lúc. */
    void add(Enrollment enrollment);

    /** Thất bại nếu phiên bản đã đổi kể từ lúc đọc. */
    void save(Enrollment enrollment);
}
