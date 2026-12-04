package com.lms.learning.presentation.rest;

import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.learning.application.usecase.CompleteLesson;
import com.lms.learning.application.usecase.EnrollUseCase;
import com.lms.learning.application.usecase.WithdrawUseCase;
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

    private final EnrollUseCase enroll;
    private final WithdrawUseCase withdraw;
    private final CompleteLesson completeLesson;
    private final CurrentUserProvider currentUser;

    EnrollmentController(EnrollUseCase enroll, CompleteLesson completeLesson,
                         CurrentUserProvider currentUser, WithdrawUseCase withdraw) {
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
                new EnrollUseCase.Command(currentUser.require().id(), courseId, code)));
    }

    @DeleteMapping("/enrollments/{enrollmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void withdraw(@PathVariable UUID enrollmentId) {
        withdraw.execute(currentUser.require().id(), enrollmentId);
    }

    @PostMapping("/enrollments/{enrollmentId}/lessons/{lessonId}/completion")
    CompleteLesson.Result complete(@PathVariable UUID enrollmentId, @PathVariable UUID lessonId) {
        return completeLesson.execute(
                new CompleteLesson.Command(currentUser.require().id(), enrollmentId, lessonId));
    }
}
