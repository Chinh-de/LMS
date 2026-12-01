package com.lms.assessment.domain;

import com.lms.shared.kernel.ConflictException;
import com.lms.shared.kernel.DomainException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Bài nộp của một học viên cho một bài tập, kèm lịch sử chấm. */
public class Submission {

    private static final int MAX_FILES = 5;
    private static final int MAX_TEXT = 10_000;
    private static final int MAX_COMMENT = 4000;

    private final UUID id;
    private final UUID assignmentId;
    private final UUID studentId;
    private final List<GradeEntry> history = new ArrayList<>();
    private String text = "";
    private List<SubmittedFile> files = List.of();
    private Instant submittedAt;

    private Submission(UUID id, UUID assignmentId, UUID studentId) {
        this.id = id;
        this.assignmentId = assignmentId;
        this.studentId = studentId;
    }

    public static Submission empty(UUID id, UUID assignmentId, UUID studentId) {
        return new Submission(id, assignmentId, studentId);
    }

    public static Submission restore(UUID id, UUID assignmentId, UUID studentId, String text,
                                     List<SubmittedFile> files, Instant submittedAt,
                                     List<GradeEntry> history) {
        var submission = new Submission(id, assignmentId, studentId);
        submission.text = text;
        submission.files = List.copyOf(files);
        submission.submittedAt = submittedAt;
        submission.history.addAll(history);
        return submission;
    }

    /** Nộp lại được cho đến hạn, miễn là chưa có điểm. */
    public void submit(String newText, List<SubmittedFile> newFiles, Instant due, Instant now) {
        if (grade().isPresent()) {
            throw new ConflictException("already_graded", "Bài đã được chấm, không thể nộp lại");
        }
        if (now.isAfter(due)) {
            throw new DomainException("deadline_passed", "Đã quá hạn nộp bài");
        }
        var cleaned = newText == null ? "" : newText.strip();
        if (cleaned.isEmpty() && newFiles.isEmpty()) {
            throw new DomainException("empty_submission", "Bài nộp cần nội dung hoặc file");
        }
        if (cleaned.length() > MAX_TEXT || newFiles.size() > MAX_FILES) {
            throw new DomainException("submission_too_large",
                    "Tối đa " + MAX_TEXT + " ký tự và " + MAX_FILES + " file");
        }
        text = cleaned;
        files = List.copyOf(newFiles);
        submittedAt = now;
    }

    public void grade(int score, String comment, UUID graderId, int maxScore, Instant now) {
        if (submittedAt == null) {
            throw new DomainException("nothing_submitted", "Học viên chưa nộp bài");
        }
        var cleaned = comment == null ? "" : comment.strip();
        if (score < 0 || score > maxScore || cleaned.length() > MAX_COMMENT) {
            throw new DomainException("invalid_grade", "Điểm phải từ 0 đến " + maxScore);
        }
        history.add(new GradeEntry(score, cleaned, graderId, now, false));
    }

    /** Hoàn tác lần chấm gần nhất. Lịch sử chỉ được thêm, không xóa. */
    public void undoLastGrade(UUID graderId, Instant now) {
        if (history.isEmpty() || history.getLast().undo()) {
            throw new DomainException("nothing_to_undo", "Không có thay đổi điểm nào để hoàn tác");
        }
        var previous = history.size() > 1 ? history.get(history.size() - 2) : null;
        history.add(new GradeEntry(previous == null ? null : previous.score(),
                previous == null ? "" : previous.comment(), graderId, now, true));
    }

    /** Điểm hiện tại, rỗng nếu chưa chấm. */
    public Optional<GradeEntry> grade() {
        return history.isEmpty() || history.getLast().score() == null
                ? Optional.empty() : Optional.of(history.getLast());
    }

    public UUID id() {
        return id;
    }

    public UUID assignmentId() {
        return assignmentId;
    }

    public UUID studentId() {
        return studentId;
    }

    public String text() {
        return text;
    }

    public List<SubmittedFile> files() {
        return files;
    }

    public Instant submittedAt() {
        return submittedAt;
    }

    public List<GradeEntry> history() {
        return List.copyOf(history);
    }
}
