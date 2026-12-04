package com.lms.engagement.application.usecase;

import com.lms.engagement.application.port.EmailOutbox;
import com.lms.engagement.application.port.EmailSender;
import com.lms.shared.application.UnitOfWork;

/**
 * Gửi email đang chờ, mỗi email một transaction. Nếu tiến trình chết giữa lúc gửi và lúc đánh dấu,
 * email đó được gửi lại: chấp nhận trùng còn hơn mất.
 */
public class SendPendingEmailsUseCase implements SendPendingEmails {

    private static final int BATCH = 50;

    private final EmailOutbox outbox;
    private final EmailSender sender;
    private final UnitOfWork unitOfWork;

    public SendPendingEmailsUseCase(EmailOutbox outbox, EmailSender sender, UnitOfWork unitOfWork) {
        this.outbox = outbox;
        this.sender = sender;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public int execute() {
        int sent = 0;
        for (int i = 0; i < BATCH; i++) {
            var result = unitOfWork.execute(() -> outbox.claimNext().map(this::trySend));
            if (result.isEmpty()) {
                break;
            }
            sent += result.get() ? 1 : 0;
        }
        return sent;
    }

    private boolean trySend(EmailOutbox.Email email) {
        try {
            sender.send(email);
        } catch (RuntimeException failure) {
            outbox.markFailed(email.id(), String.valueOf(failure.getMessage()));
            return false;
        }
        outbox.markSent(email.id());
        return true;
    }
}
