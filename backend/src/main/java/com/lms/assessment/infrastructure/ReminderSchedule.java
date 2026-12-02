package com.lms.assessment.infrastructure;

import com.lms.assessment.application.usecase.RemindDueAssignmentsUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("worker")
class ReminderSchedule {

    private final RemindDueAssignmentsUseCase reminders;

    ReminderSchedule(RemindDueAssignmentsUseCase reminders) {
        this.reminders = reminders;
    }

    @Scheduled(fixedDelayString = "${lms.assessment.reminder-delay:PT1M}")
    void run() {
        reminders.execute();
    }
}
