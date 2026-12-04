package com.lms.application.usecase.engagement;

import com.lms.application.port.engagement.NotificationChannel;
import com.lms.domain.engagement.Notification;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.shared.IdempotentConsumer;
import com.lms.application.shared.UnitOfWork;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/** Gửi một thông báo đến nhiều người qua mọi kênh đang bật. */
public class NotifyUseCase implements Notify {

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

    @Override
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
