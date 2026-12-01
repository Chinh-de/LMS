package com.lms.engagement.application.usecase;

import com.lms.engagement.application.port.NotificationChannel;
import com.lms.engagement.domain.Notification;
import com.lms.identity.contracts.UserDirectory;
import com.lms.shared.application.IdempotentConsumer;
import com.lms.shared.application.UnitOfWork;

import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Gửi một thông báo đến nhiều người qua mọi kênh đang bật. */
public class NotifyUseCase {

    public record Command(UUID eventId, Collection<UUID> recipients, UUID courseId, String title,
                          String body) {}

    private final List<NotificationChannel> channels;
    private final UserDirectory users;
    private final IdempotentConsumer consumer;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public NotifyUseCase(List<NotificationChannel> channels, UserDirectory users, IdempotentConsumer consumer,
                         UnitOfWork unitOfWork, Clock clock) {
        this.channels = List.copyOf(channels);
        this.users = users;
        this.consumer = consumer;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    public void execute(Command command) {
        unitOfWork.execute(() -> {
            consumer.runOnce(command.eventId(), "engagement.notify", () -> deliver(command));
            return null;
        });
    }

    private void deliver(Command command) {
        for (var recipient : users.findByIds(command.recipients())) {
            var notification = new Notification(UUID.randomUUID(), recipient.id(), command.courseId(),
                    command.title(), command.body(), clock.instant());
            channels.forEach(channel -> channel.deliver(notification, recipient));
        }
    }
}
