package com.lms.application.port.engagement;

import com.lms.domain.engagement.Post;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface PostStore {

    void add(Post post);

    Optional<Post> findById(UUID id);

    void markDeleted(UUID id);

    /** Câu hỏi của một bài, mới nhất trước. */
    PageResult<Post> questions(UUID courseId, UUID lessonId, PageQuery page);

    /**
     * Câu hỏi chưa xóa trong các khóa mà {@code staffId} giảng dạy hoặc trợ giảng, mới nhất trước.
     * {@code courseId}, {@code lessonId} null nghĩa là không lọc. {@code unanswered}: chưa có ai ngoài người hỏi
     * trả lời.
     */
    PageResult<Post> questionsForStaff(UUID staffId, UUID courseId, UUID lessonId, boolean unanswered,
                                       PageQuery page);

    /** Trong các bài viết này, những bài do giảng viên hoặc trợ giảng của chính khóa đó viết. */
    Set<UUID> writtenByStaff(Collection<UUID> postIds);

    /** Câu trả lời của các câu hỏi, cũ nhất trước. */
    List<Post> replies(Collection<UUID> questionIds);
}
