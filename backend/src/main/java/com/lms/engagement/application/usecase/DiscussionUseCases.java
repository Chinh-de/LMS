package com.lms.engagement.application.usecase;

import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.engagement.application.port.PostStore;
import com.lms.engagement.domain.Post;
import com.lms.identity.contracts.UserDirectory;
import com.lms.identity.contracts.UserSummary;
import com.lms.learning.contracts.CourseParticipants;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Hỏi đáp theo bài: học viên đang mở được bài, cùng giảng viên và trợ giảng. */
public class DiscussionUseCases {

    public record PostView(UUID id, UUID authorId, String authorName, boolean fromStaff, String body,
                           Instant createdAt, boolean deleted, List<PostView> replies) {}

    private final PostStore posts;
    private final CourseMembershipQuery memberships;
    private final CourseParticipants participants;
    private final UserDirectory users;
    private final Clock clock;

    public DiscussionUseCases(PostStore posts, CourseMembershipQuery memberships,
                              CourseParticipants participants, UserDirectory users, Clock clock) {
        this.posts = posts;
        this.memberships = memberships;
        this.participants = participants;
        this.users = users;
        this.clock = clock;
    }

    public UUID write(UUID actorId, UUID courseId, UUID lessonId, UUID parentId, String body) {
        requireParticipant(actorId, courseId, lessonId);
        var parent = parentId == null ? null : post(courseId, parentId);
        var created = Post.write(courseId, lessonId, parent, actorId, body, clock.instant());
        posts.add(created);
        return created.id();
    }

    public PageResult<PostView> list(UUID actorId, UUID courseId, UUID lessonId, PageQuery page) {
        requireParticipant(actorId, courseId, lessonId);
        var questions = posts.questions(courseId, lessonId, page);
        var replies = posts.replies(questions.items().stream().map(Post::id).toList());

        var everyone = new ArrayList<>(questions.items());
        everyone.addAll(replies);
        var authorIds = everyone.stream().map(Post::authorId).collect(Collectors.toSet());
        var names = users.findByIds(authorIds).stream()
                .collect(Collectors.toMap(UserSummary::id, UserSummary::displayName));
        var staff = authorIds.stream()
                .filter(id -> memberships.roleOf(id, courseId).isPresent())
                .collect(Collectors.toSet());

        var items = questions.items().stream()
                .map(question -> view(question, names.get(question.authorId()),
                        staff.contains(question.authorId()),
                        replies.stream()
                                .filter(reply -> reply.parentId().equals(question.id()))
                                .map(reply -> view(reply, names.get(reply.authorId()),
                                        staff.contains(reply.authorId()), List.of()))
                                .toList()))
                .toList();
        return new PageResult<>(items, questions.page(), questions.size(), questions.total());
    }

    /** Tác giả xóa bài của mình; giảng viên và trợ giảng xóa được mọi bài trong khóa. */
    public void delete(UUID actorId, UUID courseId, UUID postId) {
        var target = post(courseId, postId);
        if (!target.authorId().equals(actorId) && memberships.roleOf(actorId, courseId).isEmpty()) {
            throw new ForbiddenException("not_your_post", "Bạn không xóa được nội dung này");
        }
        posts.markDeleted(postId);
    }

    private static PostView view(Post post, String authorName, boolean fromStaff, List<PostView> replies) {
        return new PostView(post.id(), post.authorId(), authorName, fromStaff,
                post.deleted() ? "" : post.body(), post.createdAt(), post.deleted(), replies);
    }

    private void requireParticipant(UUID actorId, UUID courseId, UUID lessonId) {
        if (memberships.roleOf(actorId, courseId).isEmpty()
                && !participants.canOpenLesson(actorId, courseId, lessonId)) {
            throw new ForbiddenException("discussion_not_available", "Bạn chưa mở được bài học này");
        }
    }

    private Post post(UUID courseId, UUID postId) {
        return posts.findById(postId)
                .filter(p -> p.courseId().equals(courseId))
                .orElseThrow(() -> new NotFoundException("post_not_found", "Không tìm thấy nội dung"));
    }
}
