package com.lms.learning.infrastructure;

import org.springframework.dao.OptimisticLockingFailureException;

import java.util.function.Supplier;

/** Mỗi lần thử là một transaction mới. Chỉ dùng cho thao tác idempotent. */
final class OptimisticRetry {

    private static final int MAX_ATTEMPTS = 3;

    private OptimisticRetry() {
    }

    static <T> T run(Supplier<T> work) {
        for (int attempt = 1; ; attempt++) {
            try {
                return work.get();
            } catch (OptimisticLockingFailureException conflict) {
                if (attempt == MAX_ATTEMPTS) {
                    throw conflict;
                }
            }
        }
    }
}
