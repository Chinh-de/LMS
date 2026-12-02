package com.lms.course.application.port;

import java.util.List;
import com.lms.course.domain.CourseStatus;
import com.lms.course.domain.MemberRole;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.util.UUID;

public interface CourseCatalog {

    record CourseSummary(UUID id, String title, String summary, UUID categoryId, UUID coverAssetId,
                         String subject) {}

    record ManagedCourse(UUID id, String title, CourseStatus status, MemberRole myRole) {}

    /**
     * Khóa đã xuất bản. {@code categoryId} bằng null nghĩa là mọi danh mục; {@code text} rỗng nghĩa là
     * không tìm, ngược lại tìm trong tên và mô tả ngắn, không phân biệt hoa thường.
     */
    PageResult<CourseSummary> published(UUID categoryId, String subject, String text, PageQuery query);

    /** Các môn đang có khóa xuất bản, theo thứ tự chữ cái. */
    List<String> publishedSubjects();

    PageResult<ManagedCourse> managedBy(UUID userId, PageQuery query);
}
