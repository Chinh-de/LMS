package com.lms.assessment.presentation.rest;

import com.lms.assessment.application.query.ViewGradingInbox;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
class GradingInboxController {

    record SubmissionResponse(UUID id, UUID courseId, UUID assignmentId, String assignmentTitle, int maxScore,
                              UUID studentId, String studentName, String text,
                              List<AssignmentController.FileResponse> files, Instant submittedAt, Integer score,
                              List<AssignmentController.GradeEntryResponse> history) {

        static SubmissionResponse of(ViewGradingInbox.Item s) {
            return new SubmissionResponse(s.id(), s.courseId(), s.assignmentId(), s.assignmentTitle(),
                    s.maxScore(), s.studentId(), s.studentName(), s.text(),
                    AssignmentController.FileResponse.of(s.files()), s.submittedAt(), s.score(),
                    AssignmentController.GradeEntryResponse.of(s.history()));
        }
    }

    private final ViewGradingInbox inbox;
    private final CurrentUserProvider currentUser;

    GradingInboxController(ViewGradingInbox inbox, CurrentUserProvider currentUser) {
        this.inbox = inbox;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/v1/teaching/submissions")
    PageResult<SubmissionResponse> list(@RequestParam(required = false) UUID courseId,
                                            @RequestParam(required = false) UUID assignmentId,
                                            @RequestParam(required = false) Boolean graded,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        var found = inbox.execute(currentUser.require().id(), courseId, assignmentId, graded,
                new PageQuery(page, size));
        return new PageResult<>(found.items().stream().map(SubmissionResponse::of).toList(),
                found.page(), found.size(), found.total());
    }
}
