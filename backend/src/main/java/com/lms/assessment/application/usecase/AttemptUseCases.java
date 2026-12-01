package com.lms.assessment.application.usecase;

import com.lms.assessment.application.port.AttemptRepository;
import com.lms.assessment.application.port.QuestionRepository;
import com.lms.assessment.application.port.QuizRepository;
import com.lms.assessment.contracts.QuizAccessPolicy;
import com.lms.assessment.contracts.QuizGraded;
import com.lms.assessment.domain.Answer;
import com.lms.assessment.domain.Attempt;
import com.lms.assessment.domain.Quiz;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.ConflictException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Học viên làm bài: bắt đầu, tự lưu, nộp; và tự nộp khi hết giờ. */
public class AttemptUseCases {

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

    /** Đang có lượt dở thì trả lại lượt đó (tải lại trang, rớt mạng); nếu không thì sinh đề mới. */
    public AttemptView start(UUID studentId, UUID courseId, UUID quizId) {
        requireAccess(studentId, courseId, quizId);
        var quiz = quiz(quizId);
        submitOverdue(attempts.findByStudent(studentId, quizId, courseId));
        return unitOfWork.execute(() -> {
            var previous = attempts.findByStudent(studentId, quizId, courseId);
            var open = previous.stream().filter(a -> a.submittedAt().isEmpty()).findFirst();
            if (open.isPresent()) {
                return AttemptView.of(open.get(), quiz.title());
            }
            if (previous.size() >= quiz.maxAttempts()) {
                throw new ConflictException("no_attempts_left", "Bạn đã dùng hết số lượt làm bài");
            }
            var attempt = Attempt.start(UUID.randomUUID(), quizId, courseId, studentId, previous.size() + 1,
                    quiz.generate(questions.findAll(quiz.courseId()), new Random()), clock.instant(),
                    Duration.ofMinutes(quiz.durationMinutes()));
            attempts.add(attempt);
            return AttemptView.of(attempt, quiz.title());
        });
    }

    public AttemptView view(UUID studentId, UUID attemptId) {
        return unitOfWork.execute(() -> {
            var attempt = owned(studentId, attemptId);
            if (attempt.isOverdue(clock.instant())) {
                grade(attempt);
            }
            return AttemptView.of(attempt, quiz(attempt.quizId()).title());
        });
    }

    public AttemptView save(UUID studentId, UUID attemptId, long revision, Map<UUID, Answer> answers) {
        return unitOfWork.execute(() -> {
            var attempt = owned(studentId, attemptId);
            requireAccess(studentId, attempt.courseId(), attempt.quizId());
            attempt.save(revision, answers, clock.instant());
            attempts.save(attempt);
            return AttemptView.of(attempt, quiz(attempt.quizId()).title());
        });
    }

    /**
     * Idempotent. {@code answers} là bản cuối trên trình duyệt; đến trễ thì bỏ qua và chấm bản đã lưu.
     */
    public AttemptView submit(UUID studentId, UUID attemptId, Long revision, Map<UUID, Answer> answers) {
        return unitOfWork.execute(() -> {
            var attempt = owned(studentId, attemptId);
            if (attempt.submittedAt().isEmpty()) {
                if (revision != null && answers != null && !attempt.isOverdue(clock.instant())) {
                    attempt.save(revision, answers, clock.instant());
                }
                grade(attempt);
            }
            return AttemptView.of(attempt, quiz(attempt.quizId()).title());
        });
    }

    /** Nộp các lượt đã quá hạn. Trả về số lượt vừa nộp. */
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

    private Quiz quiz(UUID quizId) {
        return quizzes.findById(quizId)
                .orElseThrow(() -> new NotFoundException("quiz_not_found", "Không tìm thấy bài kiểm tra"));
    }
}
