package com.lms.course.application.query;

import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import java.net.URI;
import java.util.List;
import java.util.UUID;

/** Dữ liệu cho khách chưa đăng nhập: chỉ khóa đã xuất bản, không có nội dung bài và email. */
public interface BrowsePublicCourses {

    record Card(UUID id, String title, String summary, String categoryName, URI coverUrl, String subject) {}

    record LessonTitle(String title, String type) {}

    record SectionOutline(String title, List<LessonTitle> lessons) {}

    record Preview(UUID id, String title, String summary, String description, String categoryName,
                   URI coverUrl, List<String> instructors, boolean requiresCode,
                   List<SectionOutline> sections) {}

    List<String> subjects();

    PageResult<Card> search(UUID categoryId, String subject, String text, PageQuery page);

    Preview preview(UUID courseId);
}
