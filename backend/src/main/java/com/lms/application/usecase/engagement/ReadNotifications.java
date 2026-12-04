package com.lms.application.usecase.engagement;

import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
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
