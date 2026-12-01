package com.lms.course.infrastructure.persistence;

import com.lms.course.application.port.CourseCatalog;
import com.lms.course.domain.CourseStatus;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
class JpaCourseCatalog implements CourseCatalog {

    private final CourseSpringDataRepository jpa;

    JpaCourseCatalog(CourseSpringDataRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public PageResult<CourseSummary> published(UUID categoryId, PageQuery query) {
        var page = categoryId == null
                ? jpa.summariesByStatus(CourseStatus.PUBLISHED, pageable(query))
                : jpa.summariesByStatusAndCategory(CourseStatus.PUBLISHED, categoryId, pageable(query));
        return result(page, query);
    }

    @Override
    public PageResult<CourseSummary> managedBy(UUID userId, PageQuery query) {
        return result(jpa.summariesByMember(userId, pageable(query)), query);
    }

    private static Pageable pageable(PageQuery query) {
        return PageRequest.of(query.page(), query.size());
    }

    private static PageResult<CourseSummary> result(Page<CourseSummary> page, PageQuery query) {
        return new PageResult<>(page.getContent(), query.page(), query.size(), page.getTotalElements());
    }
}
