package com.lms.learning.infrastructure.persistence;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface EnrollmentSpringDataRepository extends JpaRepository<EnrollmentJpaEntity, UUID> {

    @Query("select e.studentId from EnrollmentJpaEntity e where e.courseId = ?1")
    List<UUID> findStudentIds(UUID courseId);

    boolean existsByStudentIdAndCourseId(UUID studentId, UUID courseId);

    Optional<EnrollmentJpaEntity> findByStudentIdAndCourseId(UUID studentId, UUID courseId);

    Page<EnrollmentJpaEntity> findByStudentIdOrderByLastActivityAtDescIdAsc(UUID studentId, Pageable page);

    List<EnrollmentJpaEntity> findByCourseIdAndCompletedAtIsNull(UUID courseId);

    List<EnrollmentJpaEntity> findByCourseId(UUID courseId);
}
