package com.lms.assessment.presentation.rest;

import com.lms.assessment.application.usecase.AssignmentUseCases;
import com.lms.assessment.domain.Assignment;
import com.lms.assessment.domain.SubmittedFile;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class AssignmentController {

    record CreatedResponse(UUID id) {}

    record ExtensionRequest(@NotNull Instant dueAt) {}

    record SubmitRequest(String text, @NotNull List<SubmittedFile> files) {}

    record GradeRequest(@NotNull Integer score, String comment) {}

    private final AssignmentUseCases assignments;
    private final CurrentUserProvider currentUser;

    AssignmentController(AssignmentUseCases assignments, CurrentUserProvider currentUser) {
        this.assignments = assignments;
        this.currentUser = currentUser;
    }

    @GetMapping("/courses/{courseId}/assignments")
    List<Assignment> list(@PathVariable UUID courseId) {
        return assignments.list(actor(), courseId);
    }

    @PostMapping("/courses/{courseId}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse create(@PathVariable UUID courseId, @RequestBody AssignmentUseCases.Draft draft) {
        return new CreatedResponse(assignments.create(actor(), courseId, draft));
    }

    @PutMapping("/assignments/{assignmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable UUID assignmentId, @RequestBody AssignmentUseCases.Draft draft) {
        assignments.update(actor(), assignmentId, draft);
    }

    @PutMapping("/assignments/{assignmentId}/extensions/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void extend(@PathVariable UUID assignmentId, @PathVariable UUID studentId,
                @Valid @RequestBody ExtensionRequest request) {
        assignments.extend(actor(), assignmentId, studentId, request.dueAt());
    }

    @GetMapping("/assignments/{assignmentId}/submission")
    AssignmentUseCases.MySubmission mine(@PathVariable UUID assignmentId) {
        return assignments.mine(actor(), assignmentId);
    }

    @PutMapping("/assignments/{assignmentId}/submission")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void submit(@PathVariable UUID assignmentId, @Valid @RequestBody SubmitRequest request) {
        assignments.submit(actor(), assignmentId, request.text(), request.files());
    }

    @GetMapping("/assignments/{assignmentId}/submissions")
    PageResult<AssignmentUseCases.SubmissionDetail> submissions(
            @PathVariable UUID assignmentId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return assignments.submissions(actor(), assignmentId, new PageQuery(page, size));
    }

    @GetMapping("/submissions/{submissionId}")
    AssignmentUseCases.SubmissionDetail submission(@PathVariable UUID submissionId) {
        return assignments.submission(actor(), submissionId);
    }

    @PutMapping("/submissions/{submissionId}/grade")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void grade(@PathVariable UUID submissionId, @Valid @RequestBody GradeRequest request) {
        assignments.grade(actor(), submissionId, request.score(), request.comment());
    }

    @PostMapping("/submissions/{submissionId}/grade/undo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void undo(@PathVariable UUID submissionId) {
        assignments.undoGrade(actor(), submissionId);
    }

    private UUID actor() {
        return currentUser.require().id();
    }
}
