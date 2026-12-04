package com.lms.infrastructure.notification.engagement;

import com.lms.application.port.engagement.EmailOutbox;
import com.lms.application.port.engagement.EmailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
class SmtpEmailSender implements EmailSender {

    private final JavaMailSender mail;
    private final String from;

    SmtpEmailSender(JavaMailSender mail, @Value("${lms.notifications.email-from}") String from) {
        this.mail = mail;
        this.from = from;
    }

    @Override
    public void send(EmailOutbox.Email email) {
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email.address());
        message.setSubject(email.subject());
        message.setText(email.body());
        mail.send(message);
    }
}
