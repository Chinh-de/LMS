package com.lms.domain.learning.completion;

/** Bài đọc và tài liệu: không đo được việc đọc, nên tin học viên tự đánh dấu. */
class SelfMarkedCompletion implements LessonCompletionRule {

    @Override
    public void requireSelfCompletable() {
        // Luôn được phép
    }
}
