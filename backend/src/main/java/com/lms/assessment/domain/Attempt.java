package com.lms.assessment.domain;

import com.lms.shared.kernel.ConflictException;
import com.lms.shared.kernel.DomainException;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Một lượt làm bài. Thời hạn do server quyết định; đồng hồ của trình duyệt không được tin. */
public class Attempt {

    /** Bù độ trễ mạng cho lần lưu cuối gửi đúng lúc hết giờ. */
    public static final Duration GRACE = Duration.ofSeconds(5);
    private static final int MAX_TEXT_ANSWER = 500;

    private final UUID id;
    private final UUID quizId;
    private final UUID courseId;
    private final UUID studentId;
    private final int number;
    private final List<PaperQuestion> paper;
    private final Instant startedAt;
    private final Instant deadline;
    private final Map<UUID, Answer> answers = new HashMap<>();
    private long revision;
    private Instant submittedAt;
    private Integer scorePercent;

    private Attempt(UUID id, UUID quizId, UUID courseId, UUID studentId, int number,
                    List<PaperQuestion> paper, Instant startedAt, Instant deadline) {
        this.id = id;
        this.quizId = quizId;
        this.courseId = courseId;
        this.studentId = studentId;
        this.number = number;
        this.paper = List.copyOf(paper);
        this.startedAt = startedAt;
        this.deadline = deadline;
    }

    public static Attempt start(UUID id, UUID quizId, UUID courseId, UUID studentId, int number,
                                List<PaperQuestion> paper, Instant now, Duration duration) {
        return new Attempt(id, quizId, courseId, studentId, number, paper, now, now.plus(duration));
    }

    public static Attempt restore(UUID id, UUID quizId, UUID courseId, UUID studentId, int number,
                                  List<PaperQuestion> paper, Instant startedAt, Instant deadline,
                                  Map<UUID, Answer> answers, long revision, Instant submittedAt,
                                  Integer scorePercent) {
        var attempt = new Attempt(id, quizId, courseId, studentId, number, paper, startedAt, deadline);
        attempt.answers.putAll(answers);
        attempt.revision = revision;
        attempt.submittedAt = submittedAt;
        attempt.scorePercent = scorePercent;
        return attempt;
    }

    /**
     * Tự động lưu toàn bộ câu trả lời. Bản có revision không mới hơn bị bỏ qua, nên request đến
     * muộn không ghi đè bản mới.
     */
    public void save(long newRevision, Map<UUID, Answer> newAnswers, Instant now) {
        if (submittedAt != null) {
            throw new ConflictException("attempt_closed", "Bài đã nộp");
        }
        if (isOverdue(now)) {
            throw new DomainException("deadline_passed", "Đã hết thời gian làm bài");
        }
        if (newRevision <= revision) {
            return;
        }
        requireMatchingPaper(newAnswers);
        answers.clear();
        answers.putAll(newAnswers);
        revision = newRevision;
    }

    public boolean isOverdue(Instant now) {
        return now.isAfter(deadline.plus(GRACE));
    }

    /** Idempotent. Trả về true đúng một lần, khi bài vừa được nộp và chấm. */
    public boolean submit(ScoringStrategy scoring, Instant now) {
        if (submittedAt != null) {
            return false;
        }
        submittedAt = now.isAfter(deadline) ? deadline : now;
        double points = paper.stream()
                .filter(q -> answers.containsKey(q.questionId()))
                .mapToDouble(q -> scoring.score(q, answers.get(q.questionId())))
                .sum();
        // Cộng một lượng rất nhỏ để sai số số thực không làm 100% thành 99%
        scorePercent = (int) (points * 100 / paper.size() + 1e-9);
        return true;
    }

    private void requireMatchingPaper(Map<UUID, Answer> candidate) {
        var questions = paper.stream()
                .collect(Collectors.toMap(PaperQuestion::questionId, Function.identity()));
        candidate.forEach((questionId, answer) -> {
            var question = questions.get(questionId);
            boolean valid = question != null && answer != null
                    && answer.selected().stream().allMatch(i -> i >= 0 && i < question.options().size())
                    && (answer.text() == null || answer.text().length() <= MAX_TEXT_ANSWER);
            if (!valid) {
                throw new DomainException("invalid_answer", "Câu trả lời không khớp với đề");
            }
        });
    }

    public UUID id() {
        return id;
    }

    public UUID quizId() {
        return quizId;
    }

    public UUID courseId() {
        return courseId;
    }

    public UUID studentId() {
        return studentId;
    }

    public int number() {
        return number;
    }

    public List<PaperQuestion> paper() {
        return paper;
    }

    public Instant startedAt() {
        return startedAt;
    }

    public Instant deadline() {
        return deadline;
    }

    public Map<UUID, Answer> answers() {
        return Map.copyOf(answers);
    }

    public long revision() {
        return revision;
    }

    public Optional<Instant> submittedAt() {
        return Optional.ofNullable(submittedAt);
    }

    public Optional<Integer> scorePercent() {
        return Optional.ofNullable(scorePercent);
    }
}
