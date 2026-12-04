package com.lms.engagement.presentation.rest;

import com.lms.engagement.application.port.NotificationInbox;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Chỉ đọc và đánh dấu hộp thư của chính người gọi, nên dùng thẳng port. */
@RestController
@RequestMapping("/api/v1/notifications")
class NotificationController {

    record InboxResponse(long unread, PageResult<NotificationInbox.Entry> page) {}

    private final NotificationInbox inbox;
    private final CurrentUserProvider currentUser;

    NotificationController(NotificationInbox inbox, CurrentUserProvider currentUser) {
        this.inbox = inbox;
        this.currentUser = currentUser;
    }

    @GetMapping
    InboxResponse list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "20") int size) {
        var me = currentUser.require().id();
        return new InboxResponse(inbox.unreadCount(me), inbox.find(me, new PageQuery(page, size)));
    }

    @PostMapping("/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(@PathVariable UUID notificationId) {
        inbox.markRead(currentUser.require().id(), notificationId);
    }
}
