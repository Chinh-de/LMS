package com.lms.presentation.rest.learning;

import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.application.usecase.learning.CompleteLesson;
import com.lms.application.usecase.learning.Enroll;
import com.lms.application.usecase.learning.Withdraw;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class EnrollmentController {

    record EnrollRequest(String code) {}

    record CreatedResponse(UUID id) {}

    record CompletionResponse(int progressPercent) {}

    private final Enroll enroll;
    private final Withdraw withdraw;
    private final CompleteLesson completeLesson;
    private final CurrentUserProvider currentUser;

    EnrollmentController(Enroll enroll, CompleteLesson completeLesson,
                         CurrentUserProvider currentUser, Withdraw withdraw) {
        this.withdraw = withdraw;
        this.enroll = enroll;
        this.completeLesson = completeLesson;
        this.currentUser = currentUser;
    }

    @PostMapping("/courses/{courseId}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse enroll(@PathVariable UUID courseId,
                           @RequestBody(required = false) EnrollRequest request) {
        var code = request == null ? null : request.code();
        return new CreatedResponse(enroll.execute(
                new Enroll.Command(currentUser.require().id(), courseId, code)));
    }

    @DeleteMapping("/enrollments/{enrollmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void withdraw(@PathVariable UUID enrollmentId) {
        withdraw.execute(new Withdraw.Command(currentUser.require().id(), enrollmentId));
    }

    @PostMapping("/enrollments/{enrollmentId}/lessons/{lessonId}/completion")
    CompletionResponse complete(@PathVariable UUID enrollmentId, @PathVariable UUID lessonId) {
        var result = completeLesson.execute(
                new CompleteLesson.Command(currentUser.require().id(), enrollmentId, lessonId));
        return new CompletionResponse(result.progressPercent());
    }
}
