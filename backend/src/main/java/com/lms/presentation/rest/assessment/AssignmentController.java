package com.lms.presentation.rest.assessment;

import com.lms.application.usecase.assessment.ManageAssignments;
import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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

    record AssignmentRequest(String title, String instructions, int maxScore, Instant dueAt) {

        ManageAssignments.Draft toDraft() {
            return new ManageAssignments.Draft(title, instructions, maxScore, dueAt);
        }
    }

    record FileRequest(UUID assetId, String name) {

        // Dựng bản của use case ngay khi đọc JSON để file sai bị từ chối từ lúc đọc request
        FileRequest {
            new ManageAssignments.File(assetId, name);
        }

        ManageAssignments.File toFile() {
            return new ManageAssignments.File(assetId, name);
        }
    }

    record SubmitRequest(String text, @NotNull List<FileRequest> files) {}

    record FileResponse(UUID assetId, String name) {

        static List<FileResponse> of(List<ManageAssignments.File> files) {
            return files.stream().map(f -> new FileResponse(f.assetId(), f.name())).toList();
        }
    }

    record GradeEntryResponse(Integer score, String comment, UUID graderId, Instant at, boolean undo) {

        static List<GradeEntryResponse> of(List<ManageAssignments.GradeEntry> history) {
            return history.stream()
                    .map(g -> new GradeEntryResponse(g.score(), g.comment(), g.graderId(), g.at(), g.undo()))
                    .toList();
        }
    }

    record GradeRequest(@NotNull Integer score, String comment) {}

    record StudentStatusResponse(UUID studentId, String name, String email, Instant dueAt, Instant submittedAt,
                                 Integer score) {

        static StudentStatusResponse of(ManageAssignments.StudentStatus s) {
            return new StudentStatusResponse(s.studentId(), s.name(), s.email(), s.dueAt(), s.submittedAt(),
                    s.score());
        }
    }

    record AssignmentResponse(UUID id, UUID courseId, String title, String instructions, int maxScore,
                              Instant dueAt) {

        static AssignmentResponse of(ManageAssignments.Item a) {
            return new AssignmentResponse(a.id(), a.courseId(), a.title(), a.instructions(), a.maxScore(),
                    a.dueAt());
        }
    }

    record MySubmissionResponse(Instant dueAt, String text, List<FileResponse> files,
                                Instant submittedAt, Integer score, String comment) {}

    record SubmissionResponse(UUID id, UUID studentId, String studentName, String text,
                              List<FileResponse> files, Instant submittedAt, Integer score,
                              List<GradeEntryResponse> history) {

        static SubmissionResponse of(ManageAssignments.SubmissionDetail s) {
            return new SubmissionResponse(s.id(), s.studentId(), s.studentName(), s.text(),
                    FileResponse.of(s.files()), s.submittedAt(), s.score(), GradeEntryResponse.of(s.history()));
        }
    }

    private final ManageAssignments assignments;
    private final CurrentUserProvider currentUser;

    AssignmentController(ManageAssignments assignments, CurrentUserProvider currentUser) {
        this.assignments = assignments;
        this.currentUser = currentUser;
    }

    @GetMapping("/courses/{courseId}/assignments")
    List<AssignmentResponse> list(@PathVariable UUID courseId) {
        return assignments.list(actor(), courseId).stream().map(AssignmentResponse::of).toList();
    }

    @PostMapping("/courses/{courseId}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse create(@PathVariable UUID courseId, @RequestBody AssignmentRequest request) {
        return new CreatedResponse(assignments.create(actor(), courseId, request.toDraft()));
    }

    @PutMapping("/assignments/{assignmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable UUID assignmentId, @RequestBody AssignmentRequest request) {
        assignments.update(actor(), assignmentId, request.toDraft());
    }

    @PutMapping("/assignments/{assignmentId}/extensions/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void extend(@PathVariable UUID assignmentId, @PathVariable UUID studentId,
                @Valid @RequestBody ExtensionRequest request) {
        assignments.extend(actor(), assignmentId, studentId, request.dueAt());
    }

    @GetMapping("/assignments/{assignmentId}/submission")
    MySubmissionResponse mine(@PathVariable UUID assignmentId) {
        var s = assignments.mine(actor(), assignmentId);
        return new MySubmissionResponse(s.dueAt(), s.text(), FileResponse.of(s.files()), s.submittedAt(),
                s.score(), s.comment());
    }

    @PutMapping("/assignments/{assignmentId}/submission")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void submit(@PathVariable UUID assignmentId, @Valid @RequestBody SubmitRequest request) {
        var files = request.files().stream().map(f -> f == null ? null : f.toFile()).toList();
        assignments.submit(actor(), assignmentId, request.text(), files);
    }

    @DeleteMapping("/assignments/{assignmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID assignmentId) {
        assignments.delete(actor(), assignmentId);
    }

    @GetMapping("/assignments/{assignmentId}/students")
    List<StudentStatusResponse> students(@PathVariable UUID assignmentId) {
        return assignments.students(actor(), assignmentId).stream().map(StudentStatusResponse::of).toList();
    }

    @GetMapping("/assignments/{assignmentId}/submissions")
    PageResult<SubmissionResponse> submissions(
            @PathVariable UUID assignmentId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var found = assignments.submissions(actor(), assignmentId, new PageQuery(page, size));
        return new PageResult<>(found.items().stream().map(SubmissionResponse::of).toList(),
                found.page(), found.size(), found.total());
    }

    @GetMapping("/submissions/{submissionId}")
    SubmissionResponse submission(@PathVariable UUID submissionId) {
        return SubmissionResponse.of(assignments.submission(actor(), submissionId));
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
