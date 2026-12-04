package com.lms.engagement.application.port;

public interface EmailSender {

    /** Ném RuntimeException nếu máy chủ thư không nhận. */
    void send(EmailOutbox.Email email);
}
