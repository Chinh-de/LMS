package com.lms.application.usecase.assessment;

import com.lms.application.usecase.assessment.ManageQuestionBank.Difficulty;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Giảng viên định nghĩa bài kiểm tra. Lượt đã làm giữ bản chụp đề nên sửa định nghĩa là an toàn. */
public interface ManageQuizzes {

    enum ScoringMode { ALL_OR_NOTHING, PARTIAL }

    enum GradePolicy { HIGHEST, LATEST, AVERAGE }

    record MatrixRow(String topic, Difficulty difficulty, int count) {

        // Giữ quy tắc của domain ngay lúc đọc request
        public MatrixRow {
            var level = difficulty == null ? null
                    : com.lms.domain.assessment.Difficulty.valueOf(difficulty.name());
            topic = new com.lms.domain.assessment.MatrixRow(topic, level, count).topic();
        }
    }

    /** {@code opensAt}, {@code closesAt} null nghĩa là không giới hạn phía đó. */
    record Draft(String title, List<MatrixRow> matrix, int durationMinutes, int maxAttempts,
                 int passPercent, ScoringMode scoringMode, GradePolicy gradePolicy, Instant opensAt,
                 Instant closesAt) {}

    record Item(UUID id, UUID courseId, String title, List<MatrixRow> matrix, int durationMinutes,
                int maxAttempts, int passPercent, ScoringMode scoringMode, GradePolicy gradePolicy,
                Instant opensAt, Instant closesAt) {}

    UUID create(UUID actorId, UUID courseId, Draft draft);

    void update(UUID actorId, UUID courseId, UUID quizId, Draft draft);

    List<Item> list(UUID actorId, UUID courseId);

    /** Cấp thêm lượt cho một học viên của khóa, cộng dồn với các lần cấp trước. */
    void grantAttempts(UUID actorId, UUID courseId, UUID quizId, String studentEmail, int extra);

    /** Học viên đã làm bài ít nhất một lượt, với điểm theo cách tính của bài. */
    record StudentResult(UUID studentId, String name, String email, int attemptsUsed, int attemptsAllowed,
                         int grade, boolean passed) {}

    List<StudentResult> results(UUID actorId, UUID courseId, UUID quizId);

    /** Chỉ xóa khi chưa bài học nào dùng và chưa ai làm, để không mất dữ liệu học viên. */
    void delete(UUID actorId, UUID courseId, UUID quizId);
}
