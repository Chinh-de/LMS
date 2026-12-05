package com.lms.domain.assessment;

import com.lms.kernel.DomainException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** Định nghĩa một bài kiểm tra. Đề cụ thể được sinh riêng cho từng lượt làm. */
public record Quiz(UUID id, UUID courseId, String title, List<MatrixRow> matrix, int durationMinutes,
                   int maxAttempts, int passPercent, ScoringMode scoringMode, GradePolicy gradePolicy,
                   Instant opensAt, Instant closesAt) {

    public Quiz {
        title = title == null ? "" : title.strip();
        require(!title.isEmpty() && title.length() <= 200, "Tên bài kiểm tra dài từ 1 đến 200 ký tự");
        require(matrix != null && !matrix.isEmpty() && matrix.size() <= 50, "Ma trận đề cần từ 1 đến 50 dòng");
        require(matrix.stream().map(r -> r.topic() + "|" + r.difficulty()).distinct().count() == matrix.size(),
                "Ma trận đề không được lặp chủ đề và độ khó");
        require(durationMinutes >= 1 && durationMinutes <= 600, "Thời gian làm bài từ 1 đến 600 phút");
        require(maxAttempts >= 1 && maxAttempts <= 20, "Số lượt làm từ 1 đến 20");
        require(passPercent >= 0 && passPercent <= 100, "Điểm đạt từ 0 đến 100");
        require(scoringMode != null && gradePolicy != null, "Thiếu cách chấm hoặc cách tính điểm");
        require(opensAt == null || closesAt == null || closesAt.isAfter(opensAt), "Giờ đóng phải sau giờ mở");
        matrix = List.copyOf(matrix);
    }

    /** Chỉ được bắt đầu lượt mới trong khoảng giờ mở; {@code null} là không giới hạn phía đó. */
    public void requireOpen(Instant now) {
        if (opensAt != null && now.isBefore(opensAt)) {
            throw new DomainException("quiz_not_open", "Bài kiểm tra chưa đến giờ mở");
        }
        // Đúng giờ đóng cũng coi là đã đóng: lượt mới sẽ không còn giây nào để làm
        if (closesAt != null && !now.isBefore(closesAt)) {
            throw new DomainException("quiz_closed", "Bài kiểm tra đã đóng");
        }
    }

    /** Hạn nộp của lượt bắt đầu lúc {@code now}: đủ thời gian làm bài nhưng không quá giờ đóng. */
    public Instant deadlineFor(Instant now) {
        var deadline = now.plus(Duration.ofMinutes(durationMinutes));
        return closesAt != null && closesAt.isBefore(deadline) ? closesAt : deadline;
    }

    /** Chọn câu theo ma trận, đảo thứ tự câu và thứ tự lựa chọn. */
    public List<PaperQuestion> generate(List<Question> bank, Random random) {
        var paper = new ArrayList<PaperQuestion>();
        for (var row : matrix) {
            var candidates = new ArrayList<>(bank.stream()
                    .filter(q -> q.topic().equals(row.topic()) && q.difficulty() == row.difficulty())
                    .toList());
            if (candidates.size() < row.count()) {
                throw new DomainException("not_enough_questions", "Ngân hàng chỉ có " + candidates.size()
                        + " câu chủ đề \"" + row.topic() + "\" mức " + row.difficulty()
                        + ", cần " + row.count());
            }
            Collections.shuffle(candidates, random);
            candidates.subList(0, row.count()).forEach(q -> paper.add(PaperQuestion.of(q, random)));
        }
        Collections.shuffle(paper, random);
        return List.copyOf(paper);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw invalid(message);
        }
    }

    static DomainException invalid(String message) {
        return new DomainException("invalid_quiz", message);
    }
}
