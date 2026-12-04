package com.lms.course.infrastructure.persistence;

import java.util.List;
import com.lms.course.application.port.CourseCatalog;
import com.lms.course.domain.CourseStatus;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Locale;
import java.util.UUID;

@Repository
class JpaCourseCatalog implements CourseCatalog {

    private final CourseSpringDataRepository jpa;

    JpaCourseCatalog(CourseSpringDataRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<String> publishedSubjects() {
        return jpa.subjects(CourseStatus.PUBLISHED);
    }

    @Override
    public PageResult<CourseSummary> published(UUID categoryId, String subject, String text, PageQuery query) {
        var needle = text == null ? "" : text.strip().toLowerCase(Locale.ROOT);
        return result(jpa.search(CourseStatus.PUBLISHED, categoryId, subject == null ? "" : subject.strip(), needle,
                pageable(query)), query);
    }

    @Override
    public PageResult<ManagedCourse> managedBy(UUID userId, PageQuery query) {
        return result(jpa.summariesByMember(userId, pageable(query)), query);
    }

    private static Pageable pageable(PageQuery query) {
        return PageRequest.of(query.page(), query.size());
    }

    private static <T> PageResult<T> result(Page<T> page, PageQuery query) {
        return new PageResult<>(page.getContent(), query.page(), query.size(), page.getTotalElements());
    }
}
