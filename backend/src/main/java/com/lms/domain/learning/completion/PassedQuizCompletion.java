package com.lms.domain.learning.completion;

import com.lms.kernel.DomainException;

/** Bài kiểm tra chỉ hoàn thành khi được chấm đạt, qua event từ phần assessment. */
class PassedQuizCompletion implements LessonCompletionRule {

    @Override
    public void requireSelfCompletable() {
        throw new DomainException("quiz_not_passed", "Hãy làm bài kiểm tra đạt để hoàn thành bài này");
    }

    @Override
    public boolean completedByQuiz() {
        return true;
    }
}
