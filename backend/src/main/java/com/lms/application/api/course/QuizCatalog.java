package com.lms.application.api.course;

import java.util.Optional;
import java.util.UUID;

/** Đảo phụ thuộc: course không được phụ thuộc assessment, nên khai báo câu hỏi và assessment trả lời. */
public interface QuizCatalog {

    Optional<UUID> courseOfQuiz(UUID quizId);
}
