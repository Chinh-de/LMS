package com.lms.infrastructure.learning;

import com.lms.application.usecase.learning.CompleteLesson;

/** Bọc ngoài use case để thử lại khi hai request cùng ghi một lượt học. */
public class RetryingCompleteLesson implements CompleteLesson {

    private final CompleteLesson delegate;

    public RetryingCompleteLesson(CompleteLesson delegate) {
        this.delegate = delegate;
    }

    @Override
    public Result execute(Command command) {
        return OptimisticRetry.run(() -> delegate.execute(command));
    }
}
