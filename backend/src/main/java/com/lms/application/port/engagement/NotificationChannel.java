package com.lms.application.port.engagement;

import com.lms.domain.engagement.Notification;
import com.lms.application.api.identity.UserSummary;

/**
 * Một kênh gửi thông báo (Strategy, xem docs/patterns/notification-channel.md). Được gọi trong
 * transaction xử lý event, nên chỉ được ghi vào cơ sở dữ liệu; việc gửi ra ngoài làm sau.
 */
public interface NotificationChannel {

    /** Tên dùng trong cấu hình {@code lms.notifications.channels}. */
    String name();

    void deliver(Notification notification, UserSummary recipient);
}
