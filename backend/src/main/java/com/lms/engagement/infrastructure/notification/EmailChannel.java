package com.lms.engagement.infrastructure.notification;

import com.lms.engagement.application.port.EmailOutbox;
import com.lms.engagement.application.port.NotificationChannel;
import com.lms.engagement.domain.Notification;
import com.lms.identity.contracts.UserSummary;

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
