package com.lms.application.api.course;

import java.util.UUID;

/** Đảo phụ thuộc: course hỏi, assessment trả lời bài kiểm tra có sinh được đề không. */
@FunctionalInterface
public interface QuizReadiness {

    /** Ngân hàng câu hỏi hiện có đủ câu cho ma trận đề. */
    boolean canBuildPaper(UUID quizId);
}
