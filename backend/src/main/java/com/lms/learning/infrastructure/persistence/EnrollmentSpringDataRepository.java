package com.lms.learning.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface EnrollmentSpringDataRepository extends JpaRepository<EnrollmentJpaEntity, UUID> {

    boolean existsByStudentIdAndCourseId(UUID studentId, UUID courseId);
}
