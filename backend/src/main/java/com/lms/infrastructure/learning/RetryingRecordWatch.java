package com.lms.infrastructure.learning;

import com.lms.application.usecase.learning.RecordWatch;

/** Hợp các đoạn đã xem là idempotent nên thử lại an toàn. */
public class RetryingRecordWatch implements RecordWatch {

    private final RecordWatch delegate;

    public RetryingRecordWatch(RecordWatch delegate) {
        this.delegate = delegate;
    }

    @Override
    public Result execute(Command command) {
        return OptimisticRetry.run(() -> delegate.execute(command));
    }
}
