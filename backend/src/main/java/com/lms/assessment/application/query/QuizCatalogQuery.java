package com.lms.assessment.application.query;

import com.lms.assessment.application.port.QuizRepository;
import com.lms.assessment.domain.Quiz;
import com.lms.course.contracts.QuizCatalog;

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
