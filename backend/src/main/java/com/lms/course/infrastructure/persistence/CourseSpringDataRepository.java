package com.lms.course.infrastructure.persistence;

import com.lms.course.application.port.CourseCatalog.CourseSummary;
import com.lms.course.domain.CourseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

interface CourseSpringDataRepository extends JpaRepository<CourseJpaEntity, UUID> {

    @Query(value = """
            select new com.lms.course.application.port.CourseCatalog$CourseSummary(c.id, c.title, c.status)
            from CourseJpaEntity c where c.status = :status order by c.title, c.id""",
            countQuery = "select count(c) from CourseJpaEntity c where c.status = :status")
    Page<CourseSummary> summariesByStatus(@Param("status") CourseStatus status, Pageable pageable);

    @Query(value = """
            select new com.lms.course.application.port.CourseCatalog$CourseSummary(c.id, c.title, c.status)
            from CourseJpaEntity c where c.status = :status and c.categoryId = :categoryId
            order by c.title, c.id""",
            countQuery = """
            select count(c) from CourseJpaEntity c
            where c.status = :status and c.categoryId = :categoryId""")
    Page<CourseSummary> summariesByStatusAndCategory(@Param("status") CourseStatus status,
                                                     @Param("categoryId") UUID categoryId, Pageable pageable);

    @Query(value = """
            select new com.lms.course.application.port.CourseCatalog$ManagedCourse(c.id, c.title, c.status, value(m))
            from CourseJpaEntity c join c.members m where key(m) = :userId order by c.title, c.id""",
            countQuery = "select count(c) from CourseJpaEntity c join c.members m where key(m) = :userId")
    Page<com.lms.course.application.port.CourseCatalog.ManagedCourse> summariesByMember(@Param("userId") UUID userId, Pageable pageable);
}
