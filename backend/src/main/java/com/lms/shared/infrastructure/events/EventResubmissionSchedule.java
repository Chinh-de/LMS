package com.lms.shared.infrastructure.events;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.modulith.events.CompletedEventPublications;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Duration;

/** Chỉ worker chạy lịch gửi lại, để nhiều tiến trình API không cùng gửi lại một lúc. */
@Configuration(proxyBeanMethods = false)
@Profile("worker")
@EnableScheduling
class EventResubmissionSchedule {

    private static final Duration MIN_AGE = Duration.ofMinutes(1);
    private static final Duration KEEP_COMPLETED = Duration.ofDays(7);

    private final IncompletePublicationResubmitter resubmitter;

    private final CompletedEventPublications completed;

    EventResubmissionSchedule(IncompleteEventPublications publications,
                              CompletedEventPublications completed) {
        this.resubmitter = new IncompletePublicationResubmitter(publications);
        this.completed = completed;
    }

    @Scheduled(fixedDelay = 24, initialDelay = 1, timeUnit = java.util.concurrent.TimeUnit.HOURS)
    void purgeCompleted() {
        completed.deletePublicationsOlderThan(KEEP_COMPLETED);
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 30_000)
    void resubmit() {
        resubmitter.resubmitOlderThan(MIN_AGE);
    }
}
