package com.lms.application.query.assessment;

import com.lms.application.port.assessment.QuizRepository;
import com.lms.domain.assessment.Quiz;
import com.lms.application.api.course.QuizCatalog;
import com.lms.application.api.course.QuizReadiness;
import com.lms.application.port.assessment.QuestionRepository;

import com.lms.kernel.DomainException;

import java.util.Optional;
import java.util.Random;
import java.util.UUID;

public class QuizCatalogQuery implements QuizCatalog, QuizReadiness {

    private final QuizRepository quizzes;
    private final QuestionRepository questions;

    public QuizCatalogQuery(QuizRepository quizzes, QuestionRepository questions) {
        this.quizzes = quizzes;
        this.questions = questions;
    }

    @Override
    public Optional<UUID> courseOfQuiz(UUID quizId) {
        return quizzes.findById(quizId).map(Quiz::courseId);
    }

    @Override
    public boolean canBuildPaper(UUID quizId) {
        var quiz = quizzes.findById(quizId);
        if (quiz.isEmpty()) {
            return false;
        }
        try {
            // Sinh thử một đề, đúng như lúc học viên bấm làm bài
            quiz.get().generate(questions.findAll(quiz.get().courseId()), new Random());
            return true;
        } catch (DomainException notEnoughQuestions) {
            return false;
        }
    }
}
