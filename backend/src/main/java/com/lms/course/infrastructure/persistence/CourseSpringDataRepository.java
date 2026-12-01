package com.lms.course.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface CourseSpringDataRepository extends JpaRepository<CourseJpaEntity, UUID> {
}
