package com.lms.course.application.port;

import com.lms.course.domain.CourseStatus;
import com.lms.course.domain.MemberRole;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.util.UUID;

public interface CourseCatalog {

    record CourseSummary(UUID id, String title, CourseStatus status) {}

    record ManagedCourse(UUID id, String title, CourseStatus status, MemberRole myRole) {}

    /** {@code categoryId} bằng null nghĩa là mọi danh mục. */
    PageResult<CourseSummary> published(UUID categoryId, PageQuery query);

    PageResult<ManagedCourse> managedBy(UUID userId, PageQuery query);
}
