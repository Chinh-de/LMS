package com.lms.engagement.application.port;

import com.lms.engagement.domain.Post;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PostStore {

    void add(Post post);

    Optional<Post> findById(UUID id);

    void markDeleted(UUID id);

    /** Câu hỏi của một bài, mới nhất trước. */
    PageResult<Post> questions(UUID courseId, UUID lessonId, PageQuery page);

    /**
     * Câu hỏi chưa xóa của nhiều khóa, mới nhất trước. {@code unanswered}: chưa có ai ngoài người hỏi trả lời.
     */
    PageResult<Post> questionsAcross(Collection<UUID> courseIds, UUID lessonId, boolean unanswered, PageQuery page);

    /** Câu trả lời của các câu hỏi, cũ nhất trước. */
    List<Post> replies(Collection<UUID> questionIds);
}
