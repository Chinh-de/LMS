package com.lms.engagement.application.usecase;

import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Hỏi đáp theo bài học. */
public interface DiscussLessons {

    record PostView(UUID id, UUID authorId, String authorName, boolean fromStaff, String body,
                    Instant createdAt, boolean deleted, List<PostView> replies) {}

    record InboxItem(UUID courseId, UUID lessonId, PostView question) {}

    UUID write(UUID actorId, UUID courseId, UUID lessonId, UUID parentId, String body);

    PageResult<PostView> list(UUID actorId, UUID courseId, UUID lessonId, PageQuery page);

    /** Câu hỏi của mọi khóa mà người này giảng dạy hoặc trợ giảng. */
    PageResult<InboxItem> inbox(UUID actorId, UUID courseId, UUID lessonId, boolean unanswered, PageQuery page);

    /** Tác giả xóa bài của mình; giảng viên và trợ giảng xóa được mọi bài trong khóa. */
    void delete(UUID actorId, UUID courseId, UUID postId);
}
