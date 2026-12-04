package com.lms.presentation.schedule.engagement;

import com.lms.application.usecase.engagement.SendPendingEmails;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("worker")
class EmailSchedule {

    private final SendPendingEmails sendPendingEmails;

    EmailSchedule(SendPendingEmails sendPendingEmails) {
        this.sendPendingEmails = sendPendingEmails;
    }

    @Scheduled(fixedDelayString = "${lms.notifications.email-delay:PT10S}")
    void run() {
        sendPendingEmails.execute();
    }
}
