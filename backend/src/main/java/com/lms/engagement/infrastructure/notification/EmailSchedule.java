package com.lms.engagement.infrastructure.notification;

import com.lms.engagement.application.usecase.SendPendingEmailsUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("worker")
class EmailSchedule {

    private final SendPendingEmailsUseCase sendPendingEmails;

    EmailSchedule(SendPendingEmailsUseCase sendPendingEmails) {
        this.sendPendingEmails = sendPendingEmails;
    }

    @Scheduled(fixedDelayString = "${lms.notifications.email-delay:PT10S}")
    void run() {
        sendPendingEmails.execute();
    }
}
