package com.lms.engagement.application.usecase;

import com.lms.engagement.application.port.NotificationInbox;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.util.UUID;

public class NotificationInboxUseCases implements ReadNotifications {

    private final NotificationInbox inbox;

    public NotificationInboxUseCases(NotificationInbox inbox) {
        this.inbox = inbox;
    }

    @Override
    public Result list(UUID recipientId, PageQuery page) {
        long unread = inbox.unreadCount(recipientId);
        var found = inbox.find(recipientId, page);
        var entries = found.items().stream()
                .map(e -> new Entry(e.id(), e.courseId(), e.title(), e.body(), e.createdAt(), e.read()))
                .toList();
        return new Result(unread, new PageResult<>(entries, found.page(), found.size(), found.total()));
    }

    @Override
    public void markRead(UUID recipientId, UUID notificationId) {
        inbox.markRead(recipientId, notificationId);
    }
}
