package com.lms.engagement.domain;

import com.lms.shared.kernel.DomainException;

import java.time.Instant;
import java.util.UUID;

/** Câu hỏi ({@code parentId} null) hoặc câu trả lời trong phần hỏi đáp của một bài học. */
public record Post(UUID id, UUID courseId, UUID lessonId, UUID parentId, UUID authorId, String body,
                   Instant createdAt, boolean deleted) {

    private static final int MAX_BODY = 4000;

    public static Post write(UUID courseId, UUID lessonId, Post parent, UUID authorId, String body,
                             Instant now) {
        var text = body == null ? "" : body.strip();
        if (text.isEmpty() || text.length() > MAX_BODY) {
            throw new DomainException("invalid_post", "Nội dung dài từ 1 đến " + MAX_BODY + " ký tự");
        }
        if (parent != null && (parent.parentId() != null || !parent.lessonId().equals(lessonId)
                || !parent.courseId().equals(courseId) || parent.deleted())) {
            throw new DomainException("invalid_parent", "Chỉ trả lời được câu hỏi của bài này");
        }
        return new Post(UUID.randomUUID(), courseId, lessonId, parent == null ? null : parent.id(),
                authorId, text, now, false);
    }
}
