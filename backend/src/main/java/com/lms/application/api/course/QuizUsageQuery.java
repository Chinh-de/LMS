package com.lms.application.api.course;

import java.util.UUID;

/** Đảo phụ thuộc: assessment hỏi trước khi xóa bài kiểm tra, course trả lời. */
@FunctionalInterface
public interface QuizUsageQuery {

    /** Có bài học chưa xóa nào, ở khóa nháp hay đã công khai, đang dùng bài kiểm tra này. */
    boolean isUsedByAnyLesson(UUID quizId);
}
