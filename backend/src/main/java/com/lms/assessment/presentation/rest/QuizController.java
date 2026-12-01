package com.lms.assessment.presentation.rest;

import com.lms.assessment.application.usecase.AttemptUseCases;
import com.lms.assessment.application.query.AttemptHistoryQuery;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.web.bind.annotation.RequestParam;
import com.lms.assessment.application.usecase.AttemptView;
import com.lms.assessment.application.usecase.QuizAuthoringUseCases;
import com.lms.assessment.domain.Answer;
import com.lms.assessment.domain.Quiz;
import com.lms.identity.contracts.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class QuizController {

    record CreatedResponse(UUID id) {}

    record SaveRequest(long revision, @NotNull @Size(max = 500) Map<UUID, Answer> answers) {}

    /** Có thể để trống: nộp bản đã tự lưu. */
    record SubmitRequest(Long revision, @Size(max = 500) Map<UUID, Answer> answers) {}

    private final QuizAuthoringUseCases authoring;
    private final AttemptHistoryQuery history;
    private final AttemptUseCases attempts;
    private final CurrentUserProvider currentUser;

    QuizController(QuizAuthoringUseCases authoring, AttemptUseCases attempts,
                   CurrentUserProvider currentUser, AttemptHistoryQuery history) {
        this.history = history;
        this.authoring = authoring;
        this.attempts = attempts;
        this.currentUser = currentUser;
    }

    @GetMapping("/attempts/mine")
    PageResult<AttemptHistoryQuery.Item> history(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return history.execute(actor(), new PageQuery(page, size));
    }

    @GetMapping("/courses/{courseId}/quizzes")
    List<Quiz> list(@PathVariable UUID courseId) {
        return authoring.list(actor(), courseId);
    }

    @PostMapping("/courses/{courseId}/quizzes")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse create(@PathVariable UUID courseId, @RequestBody QuizAuthoringUseCases.Draft draft) {
        return new CreatedResponse(authoring.create(actor(), courseId, draft));
    }

    @PutMapping("/courses/{courseId}/quizzes/{quizId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable UUID courseId, @PathVariable UUID quizId,
                @RequestBody QuizAuthoringUseCases.Draft draft) {
        authoring.update(actor(), courseId, quizId, draft);
    }

    @PostMapping("/courses/{courseId}/quizzes/{quizId}/attempts")
    AttemptView start(@PathVariable UUID courseId, @PathVariable UUID quizId) {
        return attempts.start(actor(), courseId, quizId);
    }

    @GetMapping("/attempts/{attemptId}")
    AttemptView view(@PathVariable UUID attemptId) {
        return attempts.view(actor(), attemptId);
    }

    @PutMapping("/attempts/{attemptId}/answers")
    AttemptView save(@PathVariable UUID attemptId, @Valid @RequestBody SaveRequest request) {
        return attempts.save(actor(), attemptId, request.revision(), request.answers());
    }

    @PostMapping("/attempts/{attemptId}/submission")
    AttemptView submit(@PathVariable UUID attemptId,
                       @Valid @RequestBody(required = false) SubmitRequest request) {
        return attempts.submit(actor(), attemptId, request == null ? null : request.revision(),
                request == null ? null : request.answers());
    }

    private UUID actor() {
        return currentUser.require().id();
    }
}
