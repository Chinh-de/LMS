package com.lms.engagement.application.port;

import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.time.Instant;
import java.util.UUID;

/** Phần đọc của thông báo trong ứng dụng. */
public interface NotificationInbox {

    record Entry(UUID id, UUID courseId, String title, String body, Instant createdAt, boolean read) {}

    PageResult<Entry> find(UUID recipientId, PageQuery page);

    long unreadCount(UUID recipientId);

    /** Không làm gì nếu thông báo không thuộc người này. */
    void markRead(UUID recipientId, UUID notificationId);
}
