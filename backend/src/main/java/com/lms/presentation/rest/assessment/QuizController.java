package com.lms.presentation.rest.assessment;

import java.util.LinkedHashMap;
import com.lms.application.usecase.assessment.ManageQuestionBank;
import com.lms.application.query.assessment.ViewAttemptHistory;
import com.lms.application.usecase.assessment.ManageQuizzes;
import com.lms.application.usecase.assessment.TakeQuiz;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import org.springframework.web.bind.annotation.RequestParam;
import com.lms.application.api.identity.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class QuizController {

    record CreatedResponse(UUID id) {}

    record StudentResultResponse(UUID studentId, String name, String email, int attemptsUsed,
                                 int attemptsAllowed, int grade, boolean passed) {

        static StudentResultResponse of(ManageQuizzes.StudentResult r) {
            return new StudentResultResponse(r.studentId(), r.name(), r.email(), r.attemptsUsed(),
                    r.attemptsAllowed(), r.grade(), r.passed());
        }
    }

    record SummaryResponse(String title, int durationMinutes, int questionCount, int passPercent,
                           int attemptsAllowed, int attemptsUsed, Integer grade, boolean passed,
                           boolean inProgress, Instant opensAt, Instant closesAt) {

        static SummaryResponse of(TakeQuiz.Summary s) {
            return new SummaryResponse(s.title(), s.durationMinutes(), s.questionCount(), s.passPercent(),
                    s.attemptsAllowed(), s.attemptsUsed(), s.grade(), s.passed(), s.inProgress(), s.opensAt(),
                    s.closesAt());
        }
    }

    record ExtraAttemptsRequest(@NotBlank @Email String email, int extra) {}

    record AnswerRequest(List<Integer> selected, String text) {

        // Dựng bản của use case ngay khi đọc JSON để câu trả lời sai bị từ chối từ lúc đọc request
        AnswerRequest {
            new TakeQuiz.Answer(selected, text);
        }

        static Map<UUID, TakeQuiz.Answer> toAnswers(Map<UUID, AnswerRequest> requests) {
            if (requests == null) {
                return null;
            }
            // Giữ cả giá trị null để use case từ chối bằng mã lỗi của nó
            var answers = new LinkedHashMap<UUID, TakeQuiz.Answer>();
            requests.forEach((id, a) ->
                    answers.put(id, a == null ? null : new TakeQuiz.Answer(a.selected(), a.text())));
            return answers;
        }
    }

    record MatrixRowRequest(String topic, ManageQuestionBank.Difficulty difficulty, int count) {

        MatrixRowRequest {
            new ManageQuizzes.MatrixRow(topic, difficulty, count);
        }

        ManageQuizzes.MatrixRow toRow() {
            return new ManageQuizzes.MatrixRow(topic, difficulty, count);
        }
    }

    record QuizRequest(String title, List<MatrixRowRequest> matrix, int durationMinutes, int maxAttempts,
                       int passPercent, ManageQuizzes.ScoringMode scoringMode,
                       ManageQuizzes.GradePolicy gradePolicy, Instant opensAt, Instant closesAt) {

        ManageQuizzes.Draft toDraft() {
            var rows = matrix == null ? null
                    : matrix.stream().map(r -> r == null ? null : r.toRow()).toList();
            return new ManageQuizzes.Draft(title, rows, durationMinutes, maxAttempts, passPercent,
                    scoringMode, gradePolicy, opensAt, closesAt);
        }
    }

    record SaveRequest(long revision, @NotNull @Size(max = 500) Map<UUID, AnswerRequest> answers) {}

    /** Có thể để trống: nộp bản đã tự lưu. */
    record SubmitRequest(Long revision, @Size(max = 500) Map<UUID, AnswerRequest> answers) {}

    record HistoryResponse(UUID attemptId, UUID courseId, String courseTitle, String quizTitle, int number,
                           Instant submittedAt, int scorePercent, boolean passed) {

        static HistoryResponse of(ViewAttemptHistory.Item i) {
            return new HistoryResponse(i.attemptId(), i.courseId(), i.courseTitle(), i.quizTitle(), i.number(),
                    i.submittedAt(), i.scorePercent(), i.passed());
        }
    }

    record MatrixRowResponse(String topic, ManageQuestionBank.Difficulty difficulty, int count) {}

    record PaperQuestionResponse(UUID questionId, ManageQuestionBank.QuestionType type, String text,
                                 List<String> options) {}

    record AnswerResponse(List<Integer> selected, String text) {}

    record QuizResponse(UUID id, UUID courseId, String title, List<MatrixRowResponse> matrix,
                        int durationMinutes, int maxAttempts, int passPercent,
                        ManageQuizzes.ScoringMode scoringMode, ManageQuizzes.GradePolicy gradePolicy,
                        Instant opensAt, Instant closesAt) {

        static QuizResponse of(ManageQuizzes.Item q) {
            var rows = q.matrix().stream()
                    .map(r -> new MatrixRowResponse(r.topic(), r.difficulty(), r.count()))
                    .toList();
            return new QuizResponse(q.id(), q.courseId(), q.title(), rows, q.durationMinutes(),
                    q.maxAttempts(), q.passPercent(), q.scoringMode(), q.gradePolicy(), q.opensAt(), q.closesAt());
        }
    }

    record AttemptResponse(UUID attemptId, UUID quizId, String title, int number, Instant startedAt,
                           Instant deadline, long revision, List<PaperQuestionResponse> questions,
                           Map<UUID, AnswerResponse> answers, Instant submittedAt, Integer scorePercent) {

        static AttemptResponse of(TakeQuiz.View v) {
            var questions = v.questions().stream()
                    .map(q -> new PaperQuestionResponse(q.questionId(), q.type(), q.text(), q.options()))
                    .toList();
            var answers = new LinkedHashMap<UUID, AnswerResponse>();
            v.answers().forEach((id, a) -> answers.put(id, new AnswerResponse(a.selected(), a.text())));
            return new AttemptResponse(v.attemptId(), v.quizId(), v.title(), v.number(), v.startedAt(),
                    v.deadline(), v.revision(), questions, answers, v.submittedAt(), v.scorePercent());
        }
    }

    private final ManageQuizzes authoring;
    private final ViewAttemptHistory history;
    private final TakeQuiz attempts;
    private final CurrentUserProvider currentUser;

    QuizController(ManageQuizzes authoring, TakeQuiz attempts,
                   CurrentUserProvider currentUser, ViewAttemptHistory history) {
        this.history = history;
        this.authoring = authoring;
        this.attempts = attempts;
        this.currentUser = currentUser;
    }

    @GetMapping("/attempts/mine")
    PageResult<HistoryResponse> history(@RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        var found = history.execute(actor(), new PageQuery(page, size));
        return new PageResult<>(found.items().stream().map(HistoryResponse::of).toList(),
                found.page(), found.size(), found.total());
    }

    @GetMapping("/courses/{courseId}/quizzes")
    List<QuizResponse> list(@PathVariable UUID courseId) {
        return authoring.list(actor(), courseId).stream().map(QuizResponse::of).toList();
    }

    @PostMapping("/courses/{courseId}/quizzes")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse create(@PathVariable UUID courseId, @RequestBody QuizRequest request) {
        return new CreatedResponse(authoring.create(actor(), courseId, request.toDraft()));
    }

    @PutMapping("/courses/{courseId}/quizzes/{quizId}/extra-attempts")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void grantAttempts(@PathVariable UUID courseId, @PathVariable UUID quizId,
                       @Valid @RequestBody ExtraAttemptsRequest request) {
        authoring.grantAttempts(actor(), courseId, quizId, request.email().strip(), request.extra());
    }

    @PutMapping("/courses/{courseId}/quizzes/{quizId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable UUID courseId, @PathVariable UUID quizId,
                @RequestBody QuizRequest request) {
        authoring.update(actor(), courseId, quizId, request.toDraft());
    }

    @DeleteMapping("/courses/{courseId}/quizzes/{quizId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID courseId, @PathVariable UUID quizId) {
        authoring.delete(actor(), courseId, quizId);
    }

    @GetMapping("/courses/{courseId}/quizzes/{quizId}/results")
    List<StudentResultResponse> results(@PathVariable UUID courseId, @PathVariable UUID quizId) {
        return authoring.results(actor(), courseId, quizId).stream().map(StudentResultResponse::of).toList();
    }

    @GetMapping("/courses/{courseId}/quizzes/{quizId}/summary")
    SummaryResponse summary(@PathVariable UUID courseId, @PathVariable UUID quizId) {
        return SummaryResponse.of(attempts.summary(actor(), courseId, quizId));
    }

    @PostMapping("/courses/{courseId}/quizzes/{quizId}/attempts")
    AttemptResponse start(@PathVariable UUID courseId, @PathVariable UUID quizId) {
        return AttemptResponse.of(attempts.start(actor(), courseId, quizId));
    }

    @GetMapping("/attempts/{attemptId}")
    AttemptResponse view(@PathVariable UUID attemptId) {
        return AttemptResponse.of(attempts.view(actor(), attemptId));
    }

    @PutMapping("/attempts/{attemptId}/answers")
    AttemptResponse save(@PathVariable UUID attemptId, @Valid @RequestBody SaveRequest request) {
        return AttemptResponse.of(attempts.save(actor(), attemptId, request.revision(),
                AnswerRequest.toAnswers(request.answers())));
    }

    @PostMapping("/attempts/{attemptId}/submission")
    AttemptResponse submit(@PathVariable UUID attemptId,
                           @Valid @RequestBody(required = false) SubmitRequest request) {
        return AttemptResponse.of(attempts.submit(actor(), attemptId, request == null ? null : request.revision(),
                request == null ? null : AnswerRequest.toAnswers(request.answers())));
    }

    private UUID actor() {
        return currentUser.require().id();
    }
}
