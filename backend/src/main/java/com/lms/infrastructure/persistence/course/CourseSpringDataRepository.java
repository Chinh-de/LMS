package com.lms.infrastructure.persistence.course;

import com.lms.application.port.course.CourseCatalog.CourseSummary;
import com.lms.domain.course.CourseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

interface CourseSpringDataRepository extends JpaRepository<CourseJpaEntity, UUID> {

    // locate thay cho like để % và _ người dùng gõ không thành ký tự đại diện
    @Query(value = """
            select new com.lms.application.port.course.CourseCatalog$CourseSummary(
                c.id, c.title, c.summary, c.categoryId, c.coverAssetId, c.subject)
            from CourseJpaEntity c where c.status = :status
              and (:categoryId is null or c.categoryId = :categoryId)
              and (:subject = '' or c.subject = :subject)
              and (:text = '' or locate(:text, lower(c.title)) > 0 or locate(:text, lower(c.summary)) > 0)
            order by c.title, c.id""",
            countQuery = """
            select count(c) from CourseJpaEntity c where c.status = :status
              and (:categoryId is null or c.categoryId = :categoryId)
              and (:subject = '' or c.subject = :subject)
              and (:text = '' or locate(:text, lower(c.title)) > 0 or locate(:text, lower(c.summary)) > 0)""")
    Page<CourseSummary> search(@Param("status") CourseStatus status, @Param("categoryId") UUID categoryId,
                               @Param("subject") String subject,
                               @Param("text") String text, Pageable pageable);

    @Query("select distinct c.subject from CourseJpaEntity c where c.status = :status and c.subject <> '' "
            + "order by c.subject")
    java.util.List<String> subjects(@Param("status") CourseStatus status);

    @Query(value = """
            select new com.lms.application.port.course.CourseCatalog$ManagedCourse(c.id, c.title, c.status, value(m))
            from CourseJpaEntity c join c.members m where key(m) = :userId order by c.title, c.id""",
            countQuery = "select count(c) from CourseJpaEntity c join c.members m where key(m) = :userId")
    Page<com.lms.application.port.course.CourseCatalog.ManagedCourse>
    summariesByMember(@Param("userId") UUID userId, Pageable pageable);
}
