package com.lms.application.port.assessment;

import com.lms.domain.assessment.Quiz;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface QuizRepository {

    Optional<Quiz> findById(UUID id);

    List<Quiz> findByCourse(UUID courseId);

    /** Thêm mới hoặc ghi đè định nghĩa. */
    void save(Quiz quiz);

    /** Số lượt cấp thêm cho một học viên, 0 nếu chưa cấp. */
    int extraAttempts(UUID quizId, UUID studentId);

    /**
     * Cộng {@code extra} vào số lượt cấp thêm, trong một câu lệnh để các lần cấp đồng thời không mất nhau.
     * Trả về false và không đổi gì nếu tổng vượt {@code max}.
     */
    boolean addExtraAttempts(UUID quizId, UUID studentId, int extra, int max);

    /** Lượt cấp thêm của mọi học viên cho một bài kiểm tra. */
    Map<UUID, Integer> extraAttemptsOf(UUID quizId);

    /** Xóa bài kiểm tra cùng các lượt cấp thêm của nó. */
    void delete(UUID quizId);
}
