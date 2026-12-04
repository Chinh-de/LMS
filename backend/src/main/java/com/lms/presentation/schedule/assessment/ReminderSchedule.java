package com.lms.presentation.schedule.assessment;

import com.lms.application.usecase.assessment.RemindDueAssignments;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("worker")
class ReminderSchedule {

    private final RemindDueAssignments reminders;

    ReminderSchedule(RemindDueAssignments reminders) {
        this.reminders = reminders;
    }

    @Scheduled(fixedDelayString = "${lms.assessment.reminder-delay:PT1M}")
    void run() {
        reminders.execute();
    }
}
