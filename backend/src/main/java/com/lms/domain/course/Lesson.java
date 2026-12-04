package com.lms.domain.course;

import com.lms.domain.course.content.LessonContent;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Xóa mềm: ID được giữ vì module khác có thể đã lưu tiến độ theo ID này. */
public record Lesson(UUID id, UUID sectionId, String title, int position, LessonContent content,
                     Instant availableFrom, List<Attachment> attachments, boolean deleted) {

    public Lesson {
        attachments = List.copyOf(attachments);
    }

    Lesson edited(String newTitle, LessonContent newContent) {
        return new Lesson(id, sectionId, newTitle, position, newContent, availableFrom, attachments, deleted);
    }

    Lesson configured(Instant opensAt, List<Attachment> newAttachments) {
        return new Lesson(id, sectionId, title, position, content, opensAt, newAttachments, deleted);
    }

    Lesson movedTo(int newPosition) {
        return new Lesson(id, sectionId, title, newPosition, content, availableFrom, attachments, deleted);
    }

    Lesson remove() {
        return new Lesson(id, sectionId, title, position, content, availableFrom, attachments, true);
    }
}
