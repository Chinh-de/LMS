package com.lms.learning.infrastructure;

import com.lms.learning.application.usecase.CompleteLesson;
import org.springframework.dao.OptimisticLockingFailureException;

/**
 * Bọc ngoài use case để mỗi lần thử là một transaction mới. An toàn vì
 * hoàn thành bài là idempotent.
 */
public class RetryingCompleteLesson implements CompleteLesson {

    private static final int MAX_ATTEMPTS = 3;

    private final CompleteLesson delegate;

    public RetryingCompleteLesson(CompleteLesson delegate) {
        this.delegate = delegate;
    }

    @Override
    public Result execute(Command command) {
        for (int attempt = 1; ; attempt++) {
            try {
                return delegate.execute(command);
            } catch (OptimisticLockingFailureException conflict) {
                if (attempt == MAX_ATTEMPTS) {
                    throw conflict;
                }
            }
        }
    }
}
