package com.lms.learning.infrastructure.persistence;

import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.learning.domain.enrollment.Enrollment;
import com.lms.shared.kernel.ConflictException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
class JpaEnrollmentRepository implements EnrollmentRepository {

    private final EnrollmentSpringDataRepository jpa;

    JpaEnrollmentRepository(EnrollmentSpringDataRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Enrollment> findById(UUID id) {
        return jpa.findById(id).map(EnrollmentJpaEntity::toDomain);
    }

    @Override
    public boolean exists(UUID studentId, UUID courseId) {
        return jpa.existsByStudentIdAndCourseId(studentId, courseId);
    }

    @Override
    public void add(Enrollment enrollment) {
        try {
            jpa.saveAndFlush(EnrollmentJpaEntity.from(enrollment));
        } catch (DataIntegrityViolationException duplicate) {
            throw new ConflictException("already_enrolled", "Bạn đã đăng ký khóa này");
        }
    }

    @Override
    public void save(Enrollment enrollment) {
        jpa.save(EnrollmentJpaEntity.from(enrollment));
    }
}
