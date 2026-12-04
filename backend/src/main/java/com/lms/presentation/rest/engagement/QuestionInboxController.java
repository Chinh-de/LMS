package com.lms.presentation.rest.engagement;

import com.lms.application.usecase.engagement.DiscussLessons;
import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class QuestionInboxController {

    record InboxItemResponse(UUID courseId, UUID lessonId, DiscussionController.PostResponse question) {}

    private final DiscussLessons discussion;
    private final CurrentUserProvider currentUser;

    QuestionInboxController(DiscussLessons discussion, CurrentUserProvider currentUser) {
        this.discussion = discussion;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/v1/teaching/questions")
    PageResult<InboxItemResponse> list(@RequestParam(required = false) UUID courseId,
                                       @RequestParam(required = false) UUID lessonId,
                                       @RequestParam(defaultValue = "false") boolean unanswered,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "10") int size) {
        var found = discussion.inbox(currentUser.require().id(), courseId, lessonId, unanswered,
                new PageQuery(page, size));
        var items = found.items().stream()
                .map(i -> new InboxItemResponse(i.courseId(), i.lessonId(),
                        DiscussionController.PostResponse.of(i.question())))
                .toList();
        return new PageResult<>(items, found.page(), found.size(), found.total());
    }
}
