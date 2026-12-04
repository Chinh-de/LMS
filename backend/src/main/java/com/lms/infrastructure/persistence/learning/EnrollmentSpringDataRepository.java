package com.lms.infrastructure.persistence.learning;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface EnrollmentSpringDataRepository extends JpaRepository<EnrollmentJpaEntity, UUID> {

    @Query("select e.studentId from EnrollmentJpaEntity e where e.courseId = ?1 and e.withdrawnAt is null")
    List<UUID> findStudentIds(UUID courseId);

    boolean existsByStudentIdAndCourseIdAndWithdrawnAtIsNull(UUID studentId, UUID courseId);

    Optional<EnrollmentJpaEntity> findByStudentIdAndCourseId(UUID studentId, UUID courseId);

    Page<EnrollmentJpaEntity>
    findByStudentIdAndWithdrawnAtIsNullOrderByLastActivityAtDescIdAsc(UUID studentId, Pageable page);

    List<EnrollmentJpaEntity> findByCourseIdAndCompletedAtIsNullAndWithdrawnAtIsNull(UUID courseId);

    List<EnrollmentJpaEntity> findByCourseIdAndWithdrawnAtIsNull(UUID courseId);
}
