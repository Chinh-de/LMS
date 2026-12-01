package com.lms.course.application.port;

import com.lms.course.domain.CourseStatus;
import com.lms.course.domain.MemberRole;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.util.UUID;

public interface CourseCatalog {

    record CourseSummary(UUID id, String title, String summary, UUID categoryId, UUID coverAssetId) {}

    record ManagedCourse(UUID id, String title, CourseStatus status, MemberRole myRole) {}

    /**
     * Khóa đã xuất bản. {@code categoryId} bằng null nghĩa là mọi danh mục; {@code text} rỗng nghĩa là
     * không tìm, ngược lại tìm trong tên và mô tả ngắn, không phân biệt hoa thường.
     */
    PageResult<CourseSummary> published(UUID categoryId, String text, PageQuery query);

    PageResult<ManagedCourse> managedBy(UUID userId, PageQuery query);
}
