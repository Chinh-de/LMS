package com.lms.learning.infrastructure.persistence;

import com.lms.learning.application.port.out.EnrollmentRepository;
import com.lms.learning.domain.enrollment.Enrollment;
import com.lms.shared.kernel.ConflictException;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.data.domain.PageRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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
        return jpa.findById(id).filter(EnrollmentJpaEntity::active).map(EnrollmentJpaEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Enrollment> findWithdrawn(UUID studentId, UUID courseId) {
        return jpa.findByStudentIdAndCourseId(studentId, courseId)
                .filter(entity -> !entity.active())
                .map(EnrollmentJpaEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Enrollment> findByStudentAndCourse(UUID studentId, UUID courseId) {
        return jpa.findByStudentIdAndCourseId(studentId, courseId)
                .filter(EnrollmentJpaEntity::active).map(EnrollmentJpaEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Enrollment> findByStudent(UUID studentId, PageQuery page) {
        var found = jpa.findByStudentIdAndWithdrawnAtIsNullOrderByLastActivityAtDescIdAsc(
                studentId, PageRequest.of(page.page(), page.size()));
        return new PageResult<>(found.stream().map(EnrollmentJpaEntity::toDomain).toList(),
                page.page(), page.size(), found.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Enrollment> findUnfinished(UUID courseId) {
        return jpa.findByCourseIdAndCompletedAtIsNullAndWithdrawnAtIsNull(courseId).stream()
                .map(EnrollmentJpaEntity::toDomain).toList();
    }

    @Override
    public List<UUID> studentIds(UUID courseId) {
        return jpa.findStudentIds(courseId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Enrollment> findByCourse(UUID courseId) {
        return jpa.findByCourseIdAndWithdrawnAtIsNull(courseId).stream().map(EnrollmentJpaEntity::toDomain).toList();
    }

    @Override
    public boolean exists(UUID studentId, UUID courseId) {
        return jpa.existsByStudentIdAndCourseIdAndWithdrawnAtIsNull(studentId, courseId);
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
