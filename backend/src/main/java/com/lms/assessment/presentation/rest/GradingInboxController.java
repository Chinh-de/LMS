package com.lms.assessment.presentation.rest;

import com.lms.assessment.application.query.GradingInboxQuery;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class GradingInboxController {

    private final GradingInboxQuery inbox;
    private final CurrentUserProvider currentUser;

    GradingInboxController(GradingInboxQuery inbox, CurrentUserProvider currentUser) {
        this.inbox = inbox;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/v1/teaching/submissions")
    PageResult<GradingInboxQuery.Item> list(@RequestParam(required = false) UUID courseId,
                                            @RequestParam(required = false) UUID assignmentId,
                                            @RequestParam(required = false) Boolean graded,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return inbox.execute(currentUser.require().id(), courseId, assignmentId, graded, new PageQuery(page, size));
    }
}
