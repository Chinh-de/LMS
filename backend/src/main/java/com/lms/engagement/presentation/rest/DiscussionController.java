package com.lms.engagement.presentation.rest;

import com.lms.engagement.application.usecase.DiscussLessons;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses/{courseId}")
class DiscussionController {

    record PostRequest(UUID parentId, String body) {}

    record CreatedResponse(UUID id) {}

    record PostResponse(UUID id, UUID authorId, String authorName, boolean fromStaff, String body,
                        Instant createdAt, boolean deleted, List<PostResponse> replies) {

        static PostResponse of(DiscussLessons.PostView post) {
            return new PostResponse(post.id(), post.authorId(), post.authorName(), post.fromStaff(), post.body(),
                    post.createdAt(), post.deleted(), post.replies().stream().map(PostResponse::of).toList());
        }
    }

    private final DiscussLessons discussion;
    private final CurrentUserProvider currentUser;

    DiscussionController(DiscussLessons discussion, CurrentUserProvider currentUser) {
        this.discussion = discussion;
        this.currentUser = currentUser;
    }

    @GetMapping("/lessons/{lessonId}/questions-and-answers")
    PageResult<PostResponse> list(@PathVariable UUID courseId, @PathVariable UUID lessonId,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        var found = discussion.list(actor(), courseId, lessonId, new PageQuery(page, size));
        return new PageResult<>(found.items().stream().map(PostResponse::of).toList(), found.page(), found.size(),
                found.total());
    }

    @PostMapping("/lessons/{lessonId}/questions-and-answers")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse write(@PathVariable UUID courseId, @PathVariable UUID lessonId,
                          @RequestBody PostRequest request) {
        return new CreatedResponse(
                discussion.write(actor(), courseId, lessonId, request.parentId(), request.body()));
    }

    @DeleteMapping("/questions-and-answers/{postId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID courseId, @PathVariable UUID postId) {
        discussion.delete(actor(), courseId, postId);
    }

    private UUID actor() {
        return currentUser.require().id();
    }
}
