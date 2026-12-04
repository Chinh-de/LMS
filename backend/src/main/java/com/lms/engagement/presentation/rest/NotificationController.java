package com.lms.engagement.presentation.rest;

import com.lms.engagement.application.usecase.ReadNotifications;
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

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
class NotificationController {

    record EntryResponse(UUID id, UUID courseId, String title, String body, Instant createdAt, boolean read) {}

    record InboxResponse(long unread, PageResult<EntryResponse> page) {}

    private final ReadNotifications notifications;
    private final CurrentUserProvider currentUser;

    NotificationController(ReadNotifications notifications, CurrentUserProvider currentUser) {
        this.notifications = notifications;
        this.currentUser = currentUser;
    }

    @GetMapping
    InboxResponse list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "20") int size) {
        var result = notifications.list(currentUser.require().id(), new PageQuery(page, size));
        var found = result.page();
        var entries = found.items().stream()
                .map(e -> new EntryResponse(e.id(), e.courseId(), e.title(), e.body(), e.createdAt(), e.read()))
                .toList();
        return new InboxResponse(result.unread(),
                new PageResult<>(entries, found.page(), found.size(), found.total()));
    }

    @PostMapping("/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(@PathVariable UUID notificationId) {
        notifications.markRead(currentUser.require().id(), notificationId);
    }
}
