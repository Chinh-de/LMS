# Strategy: kênh gửi thông báo

## Vấn đề
Một thông báo đi qua nhiều kênh, bật tắt theo cấu hình `lms.notifications.channels`, và có thể thêm kênh mới.

## Vai trò
| Vai trò GoF | Trong dự án |
| --- | --- |
| Strategy | `NotificationChannel` |
| ConcreteStrategy | `InAppChannel`, `EmailChannel` |
| Context | `NotifyUseCase`, dùng cùng lúc mọi kênh đang bật |

## Mã

### 1. Giao diện
`backend/src/main/java/com/lms/engagement/application/port/NotificationChannel.java`

```java
/**
 * Một kênh gửi thông báo (Strategy, xem docs/patterns/notification-channel.md). Được gọi trong
 * transaction xử lý event, nên chỉ được ghi vào cơ sở dữ liệu; việc gửi ra ngoài làm sau.
 */
public interface NotificationChannel {

    /** Tên dùng trong cấu hình {@code lms.notifications.channels}. */
    String name();

    void deliver(Notification notification, UserSummary recipient);
}
```

### 2. Kênh email chỉ xếp hàng chờ
`backend/src/main/java/com/lms/engagement/infrastructure/notification/EmailChannel.java`

```java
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
```

### 3. Kênh trong ứng dụng
`backend/src/main/java/com/lms/engagement/infrastructure/notification/InAppChannel.java`

```java
@Override
public void deliver(Notification n, UserSummary recipient) {
    jdbc.update("""
            insert into engagement.notifications (id, recipient_id, course_id, title, body, created_at)
            values (?, ?, ?, ?, ?, ?)""",
            n.id(), n.recipientId(), n.courseId(), n.title(), n.body(), Timestamp.from(n.createdAt()));
}
```

### 4. Context
`backend/src/main/java/com/lms/engagement/application/usecase/NotifyUseCase.java`

```java
@Override
public void execute(Command command) {
    unitOfWork.execute(() -> {
        consumer.runOnce(command.eventId(), "engagement.notify", () -> deliver(command));
        return null;
    });
}
```

`backend/src/main/java/com/lms/engagement/application/usecase/NotifyUseCase.java`

```java
private void deliver(Command command) {
    for (var recipient : users.findByIds(command.recipients())) {
        var notification = new Notification(UUID.randomUUID(), recipient.id(), command.courseId(),
                command.title(), command.body(), clock.instant());
        channels.forEach(channel -> channel.deliver(notification, recipient));
    }
}
```

**Bằng chứng:** `NotificationIT`.
