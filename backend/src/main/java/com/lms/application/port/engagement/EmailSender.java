package com.lms.application.port.engagement;

public interface EmailSender {

    /** Ném RuntimeException nếu máy chủ thư không nhận. */
    void send(EmailOutbox.Email email);
}
