package com.lms.application.usecase.assessment;

import java.util.HashMap;
import java.util.stream.Collectors;
import com.lms.application.usecase.assessment.ManageQuestionBank.QuestionType;
import com.lms.application.port.assessment.AttemptRepository;
import com.lms.application.port.assessment.QuestionRepository;
import com.lms.application.port.assessment.QuizRepository;
import com.lms.application.api.assessment.QuizAccessPolicy;
import com.lms.application.event.assessment.QuizGraded;
import com.lms.domain.assessment.Attempt;
import com.lms.domain.assessment.MatrixRow;
import com.lms.domain.assessment.Quiz;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.ConflictException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class AttemptUseCases implements TakeQuiz {

    private final QuizRepository quizzes;
    private final QuestionRepository questions;
    private final AttemptRepository attempts;
    private final QuizAccessPolicy access;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public AttemptUseCases(QuizRepository quizzes, QuestionRepository questions, AttemptRepository attempts,
                           QuizAccessPolicy access, UnitOfWork unitOfWork, EventPublisher publisher,
                           Clock clock) {
        this.quizzes = quizzes;
        this.questions = questions;
        this.attempts = attempts;
        this.access = access;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public Summary summary(UUID studentId, UUID courseId, UUID quizId) {
        requireAccess(studentId, courseId, quizId);
        var quiz = quiz(quizId);
        // Lượt đã hết giờ được nộp trước, để không mời "làm tiếp" một lượt không còn làm được
        submitOverdue(attempts.findByStudent(studentId, quizId, courseId));
        var taken = attempts.findByStudent(studentId, quizId, courseId);
        var scores = taken.stream().flatMap(a -> a.scorePercent().stream()).toList();
        Integer grade = scores.isEmpty() ? null : quiz.gradePolicy().gradeOf(scores);
        int questionCount = quiz.matrix().stream().mapToInt(MatrixRow::count).sum();
        return new Summary(quiz.title(), quiz.durationMinutes(), questionCount, quiz.passPercent(),
                allowedAttempts(quiz, studentId), taken.size(), grade,
                grade != null && grade >= quiz.passPercent(),
                taken.stream().anyMatch(a -> a.submittedAt().isEmpty()), quiz.opensAt(), quiz.closesAt());
    }

    /** Đang có lượt dở thì trả lại lượt đó (tải lại trang, rớt mạng); nếu không thì sinh đề mới. */
    @Override
    public View start(UUID studentId, UUID courseId, UUID quizId) {
        requireAccess(studentId, courseId, quizId);
        var quiz = quiz(quizId);
        submitOverdue(attempts.findByStudent(studentId, quizId, courseId));
        return unitOfWork.execute(() -> {
            var previous = attempts.findByStudent(studentId, quizId, courseId);
            var open = previous.stream().filter(a -> a.submittedAt().isEmpty()).findFirst();
            if (open.isPresent()) {
                return describe(open.get(), quiz.title());
            }
            if (previous.size() >= allowedAttempts(quiz, studentId)) {
                throw new ConflictException("no_attempts_left", "Bạn đã dùng hết số lượt làm bài");
            }
            var now = clock.instant();
            // Lượt đang dở ở trên vẫn làm tiếp được; chỉ lượt mới phải nằm trong giờ mở
            quiz.requireOpen(now);
            var attempt = Attempt.start(UUID.randomUUID(), quizId, courseId, studentId, previous.size() + 1,
                    quiz.generate(questions.findAll(quiz.courseId()), new Random()), now,
                    Duration.between(now, quiz.deadlineFor(now)));
            attempts.add(attempt);
            return describe(attempt, quiz.title());
        });
    }

    @Override
    public View view(UUID studentId, UUID attemptId) {
        return unitOfWork.execute(() -> {
            var attempt = owned(studentId, attemptId);
            if (attempt.isOverdue(clock.instant())) {
                grade(attempt);
            }
            return describe(attempt, quiz(attempt.quizId()).title());
        });
    }

    @Override
    public View save(UUID studentId, UUID attemptId, long revision, Map<UUID, Answer> answers) {
        return unitOfWork.execute(() -> {
            var attempt = owned(studentId, attemptId);
            requireAccess(studentId, attempt.courseId(), attempt.quizId());
            attempt.save(revision, domain(answers), clock.instant());
            attempts.save(attempt);
            return describe(attempt, quiz(attempt.quizId()).title());
        });
    }

    /**
     * Idempotent. {@code answers} là bản cuối trên trình duyệt; đến trễ thì bỏ qua và chấm bản đã lưu.
     */
    @Override
    public View submit(UUID studentId, UUID attemptId, Long revision, Map<UUID, Answer> answers) {
        return unitOfWork.execute(() -> {
            var attempt = owned(studentId, attemptId);
            if (attempt.submittedAt().isEmpty()) {
                if (revision != null && answers != null && !attempt.isOverdue(clock.instant())) {
                    attempt.save(revision, domain(answers), clock.instant());
                }
                grade(attempt);
            }
            return describe(attempt, quiz(attempt.quizId()).title());
        });
    }

    @Override
    public int submitExpired() {
        var overdue = attempts.findOpenWithDeadlineBefore(clock.instant().minus(Attempt.GRACE), 100);
        overdue.forEach(this::submitIfOverdue);
        return overdue.size();
    }

    private void submitOverdue(List<Attempt> candidates) {
        candidates.stream()
                .filter(a -> a.submittedAt().isEmpty() && a.isOverdue(clock.instant()))
                .forEach(a -> submitIfOverdue(a.id()));
    }

    private void submitIfOverdue(UUID attemptId) {
        unitOfWork.execute(() -> {
            attempts.findForUpdate(attemptId)
                    .filter(a -> a.isOverdue(clock.instant()))
                    .ifPresent(this::grade);
            return null;
        });
    }

    /** Gọi trong transaction đang khóa lượt làm. */
    private void grade(Attempt attempt) {
        var quiz = quiz(attempt.quizId());
        if (!attempt.submit(quiz.scoringMode().strategy(), clock.instant())) {
            return;
        }
        attempts.save(attempt);
        var scores = attempts.findByStudent(attempt.studentId(), quiz.id(), attempt.courseId()).stream()
                .flatMap(a -> (a.id().equals(attempt.id()) ? attempt : a).scorePercent().stream())
                .toList();
        int grade = quiz.gradePolicy().gradeOf(scores);
        publisher.publish(List.of(new QuizGraded(UUID.randomUUID(), clock.instant(), attempt.studentId(),
                attempt.courseId(), quiz.id(), attempt.scorePercent().orElseThrow(), grade,
                grade >= quiz.passPercent())));
    }

    private static Map<UUID, com.lms.domain.assessment.Answer> domain(Map<UUID, Answer> answers) {
        if (answers == null) {
            return null;
        }
        // Không dùng toMap: giá trị null phải tới được Attempt để báo invalid_answer
        var result = new HashMap<UUID, com.lms.domain.assessment.Answer>();
        answers.forEach((id, a) -> result.put(id,
                a == null ? null : new com.lms.domain.assessment.Answer(a.selected(), a.text())));
        return result;
    }

    private static View describe(Attempt attempt, String title) {
        var paper = attempt.paper().stream()
                .map(q -> new Question(q.questionId(), QuestionType.valueOf(q.type().name()), q.text(),
                        q.options().stream().map(o -> o.text()).toList()))
                .toList();
        var answers = attempt.answers().entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                e -> new Answer(e.getValue().selected(), e.getValue().text())));
        return new View(attempt.id(), attempt.quizId(), title, attempt.number(), attempt.startedAt(),
                attempt.deadline(), attempt.revision(), paper, answers,
                attempt.submittedAt().orElse(null), attempt.scorePercent().orElse(null));
    }

    private Attempt owned(UUID studentId, UUID attemptId) {
        var attempt = attempts.findForUpdate(attemptId)
                .orElseThrow(() -> new NotFoundException("attempt_not_found", "Không tìm thấy lượt làm bài"));
        if (!attempt.studentId().equals(studentId)) {
            throw new ForbiddenException("not_your_attempt", "Đây không phải lượt làm bài của bạn");
        }
        return attempt;
    }

    private void requireAccess(UUID studentId, UUID courseId, UUID quizId) {
        if (!access.canTake(studentId, courseId, quizId)) {
            throw new ForbiddenException("quiz_not_available", "Bài kiểm tra chưa mở với bạn");
        }
    }

    /** Số lượt chung cộng lượt giảng viên cấp thêm cho riêng học viên. */
    private int allowedAttempts(Quiz quiz, UUID studentId) {
        return quiz.maxAttempts() + quizzes.extraAttempts(quiz.id(), studentId);
    }

    private Quiz quiz(UUID quizId) {
        return quizzes.findById(quizId)
                .orElseThrow(() -> new NotFoundException("quiz_not_found", "Không tìm thấy bài kiểm tra"));
    }
}
