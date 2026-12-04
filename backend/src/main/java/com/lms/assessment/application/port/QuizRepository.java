package com.lms.assessment.application.port;

import com.lms.assessment.domain.Quiz;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QuizRepository {

    Optional<Quiz> findById(UUID id);

    List<Quiz> findByCourse(UUID courseId);

    /** Thêm mới hoặc ghi đè định nghĩa. */
    void save(Quiz quiz);
}
