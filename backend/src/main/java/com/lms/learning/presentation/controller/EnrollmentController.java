package com.lms.learning.presentation.controller;

import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.learning.application.usecase.CompleteLesson;
import com.lms.learning.application.port.in.EnrollInputBoundary;
import com.lms.learning.application.port.in.EnrollRequestData;
import com.lms.learning.presentation.presenter.EnrollPresenter;
import com.lms.learning.presentation.request.EnrollRequest;
import com.lms.learning.presentation.response.EnrollViewModel;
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

    private final EnrollInputBoundary enroll;
    private final WithdrawUseCase withdraw;
    private final CompleteLesson completeLesson;
    private final CurrentUserProvider currentUser;

    EnrollmentController(EnrollInputBoundary enroll, CompleteLesson completeLesson,
                         CurrentUserProvider currentUser, WithdrawUseCase withdraw) {
        this.withdraw = withdraw;
        this.enroll = enroll;
        this.completeLesson = completeLesson;
        this.currentUser = currentUser;
    }

    @PostMapping("/courses/{courseId}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    EnrollViewModel enroll(@PathVariable UUID courseId,
                           @RequestBody(required = false) EnrollRequest request) {
        var code = request == null ? null : request.code();
        var presenter = new EnrollPresenter();
        enroll.execute(new EnrollRequestData(currentUser.require().id(), courseId, code), presenter);
        return presenter.viewModel();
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
