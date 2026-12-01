package com.lms.course.application.port;

import com.lms.course.domain.CourseStatus;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.util.UUID;

public interface CourseCatalog {

    record CourseSummary(UUID id, String title, CourseStatus status) {}

    PageResult<CourseSummary> published(PageQuery query);

    PageResult<CourseSummary> managedBy(UUID userId, PageQuery query);
}
