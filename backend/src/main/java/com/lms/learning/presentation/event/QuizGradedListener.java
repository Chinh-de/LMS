package com.lms.learning.presentation.event;

import com.lms.assessment.contracts.QuizGraded;
import com.lms.learning.application.usecase.CompleteQuizLessons;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class QuizGradedListener {

    private final CompleteQuizLessons completeQuizLessons;

    QuizGradedListener(CompleteQuizLessons completeQuizLessons) {
        this.completeQuizLessons = completeQuizLessons;
    }

    @ApplicationModuleListener(id = "learning.on-quiz-graded")
    void on(QuizGraded event) {
        if (event.passed()) {
            completeQuizLessons.execute(new CompleteQuizLessons.Command(
                    event.eventId(), event.studentId(), event.courseId(), event.quizId()));
        }
    }
}
