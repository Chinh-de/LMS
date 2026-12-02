package com.lms.engagement.application.usecase;

import com.lms.course.contracts.TaughtCourses;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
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

    public record InboxItem(UUID courseId, UUID lessonId, PostView question) {}

    private final TaughtCourses courses;
    private final PostStore posts;
    private final CourseMembershipQuery memberships;
    private final CourseParticipants participants;
    private final UserDirectory users;
    private final Clock clock;

    public DiscussionUseCases(PostStore posts, CourseMembershipQuery memberships,
                              CourseParticipants participants, UserDirectory users, Clock clock,
                              TaughtCourses courses) {
        this.courses = courses;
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
        return new PageResult<>(thread(questions.items()), questions.page(), questions.size(), questions.total());
    }

    /** Câu hỏi của mọi khóa mà người này giảng dạy hoặc trợ giảng. */
    public PageResult<InboxItem> inbox(UUID actorId, UUID courseId, UUID lessonId, boolean unanswered,
                                       PageQuery page) {
        var mine = courses.staffedBy(actorId);
        if (courseId != null && !mine.contains(courseId)) {
            throw new ForbiddenException("not_course_staff", "Bạn không giảng dạy khóa này");
        }
        var found = posts.questionsAcross(courseId == null ? mine : List.of(courseId), lessonId, unanswered, page);
        var views = thread(found.items());
        var items = IntStream.range(0, views.size())
                .mapToObj(i -> new InboxItem(found.items().get(i).courseId(), found.items().get(i).lessonId(),
                        views.get(i)))
                .toList();
        return new PageResult<>(items, found.page(), found.size(), found.total());
    }

    /** Ghép câu trả lời, tên người viết và đánh dấu người giảng dạy của đúng khóa chứa bài viết. */
    private List<PostView> thread(List<Post> questions) {
        var replies = posts.replies(questions.stream().map(Post::id).toList());
        var everyone = new ArrayList<>(questions);
        everyone.addAll(replies);
        var names = users.findByIds(everyone.stream().map(Post::authorId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(UserSummary::id, UserSummary::displayName));
        var staff = everyone.stream()
                .map(p -> new Authorship(p.authorId(), p.courseId()))
                .distinct()
                .filter(a -> memberships.roleOf(a.userId(), a.courseId()).isPresent())
                .collect(Collectors.toSet());
        return questions.stream()
                .map(question -> view(question, names, staff,
                        replies.stream()
                                .filter(reply -> reply.parentId().equals(question.id()))
                                .map(reply -> view(reply, names, staff, List.of()))
                                .toList()))
                .toList();
    }

    /** Tác giả xóa bài của mình; giảng viên và trợ giảng xóa được mọi bài trong khóa. */
    public void delete(UUID actorId, UUID courseId, UUID postId) {
        var target = post(courseId, postId);
        if (!target.authorId().equals(actorId) && memberships.roleOf(actorId, courseId).isEmpty()) {
            throw new ForbiddenException("not_your_post", "Bạn không xóa được nội dung này");
        }
        posts.markDeleted(postId);
    }

    private record Authorship(UUID userId, UUID courseId) {}

    private static PostView view(Post post, Map<UUID, String> names, Set<Authorship> staff, List<PostView> replies) {
        return new PostView(post.id(), post.authorId(), names.get(post.authorId()),
                staff.contains(new Authorship(post.authorId(), post.courseId())),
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
