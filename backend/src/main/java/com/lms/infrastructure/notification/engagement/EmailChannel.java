package com.lms.infrastructure.notification.engagement;

import com.lms.application.port.engagement.EmailOutbox;
import com.lms.application.port.engagement.NotificationChannel;
import com.lms.domain.engagement.Notification;
import com.lms.application.api.identity.UserSummary;

import java.util.UUID;

/** Chỉ xếp email vào hàng chờ; worker gửi sau, nên máy chủ thư hỏng không chặn kênh khác. */
public class EmailChannel implements NotificationChannel {

    private final EmailOutbox outbox;

    public EmailChannel(EmailOutbox outbox) {
        this.outbox = outbox;
    }

    @Override
    public String name() {
        return "email";
    }

    @Override
    public void deliver(Notification notification, UserSummary recipient) {
        outbox.enqueue(new EmailOutbox.Email(UUID.randomUUID(), recipient.email(), notification.title(),
                notification.body()));
    }
}
