package com.lms.application.api.course;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Nội dung một bài. Bên gọi phải tự kiểm tra người xem được phép học bài đó. */
public interface LessonContentQuery {

    record AttachmentRef(UUID assetId, String name) {}

    record LessonDetail(UUID lessonId, String title, String type, Map<String, String> data,
                        List<AttachmentRef> attachments) {}

    /** Rỗng nếu khóa chưa xuất bản, hoặc bài không thuộc khóa hay đã xóa. */
    Optional<LessonDetail> findPublishedLesson(UUID courseId, UUID lessonId);
}
