package com.lms.engagement.application.usecase;

import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import java.time.Instant;
import java.util.UUID;

/** Đọc và đánh dấu hộp thư của chính người gọi. */
public interface ReadNotifications {

    record Entry(UUID id, UUID courseId, String title, String body, Instant createdAt, boolean read) {}

    record Result(long unread, PageResult<Entry> page) {}

    Result list(UUID recipientId, PageQuery page);

    /** Không làm gì nếu thông báo không thuộc người này. */
    void markRead(UUID recipientId, UUID notificationId);
}
