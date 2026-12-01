package com.lms.course.domain;

import com.lms.course.domain.content.LessonContent;

import java.util.UUID;

/** Xóa mềm: ID được giữ vì module khác có thể đã lưu tiến độ theo ID này. */
public record Lesson(UUID id, UUID sectionId, String title, int position, LessonContent content,
                     boolean deleted) {

    Lesson edited(String newTitle, LessonContent newContent) {
        return new Lesson(id, sectionId, newTitle, position, newContent, deleted);
    }

    Lesson remove() {
        return new Lesson(id, sectionId, title, position, content, true);
    }
}
