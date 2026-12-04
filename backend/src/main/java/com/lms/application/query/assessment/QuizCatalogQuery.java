package com.lms.application.query.assessment;

import com.lms.application.port.assessment.QuizRepository;
import com.lms.domain.assessment.Quiz;
import com.lms.application.api.course.QuizCatalog;

import java.util.Optional;
import java.util.UUID;

public class QuizCatalogQuery implements QuizCatalog {

    private final QuizRepository quizzes;

    public QuizCatalogQuery(QuizRepository quizzes) {
        this.quizzes = quizzes;
    }

    @Override
    public Optional<UUID> courseOfQuiz(UUID quizId) {
        return quizzes.findById(quizId).map(Quiz::courseId);
    }
}
