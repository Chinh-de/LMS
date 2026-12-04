package com.lms.engagement.presentation.rest;

import com.lms.engagement.application.usecase.DiscussionUseCases;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class QuestionInboxController {

    private final DiscussionUseCases discussion;
    private final CurrentUserProvider currentUser;

    QuestionInboxController(DiscussionUseCases discussion, CurrentUserProvider currentUser) {
        this.discussion = discussion;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/v1/teaching/questions")
    PageResult<DiscussionUseCases.InboxItem> list(@RequestParam(required = false) UUID courseId,
                                                  @RequestParam(required = false) UUID lessonId,
                                                  @RequestParam(defaultValue = "false") boolean unanswered,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return discussion.inbox(currentUser.require().id(), courseId, lessonId, unanswered, new PageQuery(page, size));
    }
}
