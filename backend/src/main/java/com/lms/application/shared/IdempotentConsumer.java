package com.lms.application.shared;

import java.util.UUID;

/** Bảo đảm một consumer chỉ áp dụng hiệu ứng của một event một lần, dù event được giao nhiều lần. */
public interface IdempotentConsumer {

    /** Phải gọi trong transaction đang thực hiện {@code action}: đánh dấu và hiệu ứng cùng commit. */
    void runOnce(UUID eventId, String consumer, Runnable action);
}
