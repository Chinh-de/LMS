package com.lms.presentation.event.learning;

import com.lms.application.event.assessment.QuizRulesChanged;
import com.lms.application.usecase.learning.RefreshCompletions;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Bài kiểm tra đổi luật thì tính lại bài đã đạt ở mọi khóa đang dùng nó. */
@Component
class QuizRulesListener {

    private final RefreshCompletions refreshCompletions;

    QuizRulesListener(RefreshCompletions refreshCompletions) {
        this.refreshCompletions = refreshCompletions;
    }

    @ApplicationModuleListener(id = "learning.on-quiz-rules-changed")
    void on(QuizRulesChanged event) {
        refreshCompletions.execute(new RefreshCompletions.QuizCommand(event.eventId(), event.quizId()));
    }
}
