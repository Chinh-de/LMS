package com.lms.shared.infrastructure.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.EventPublication;
import org.springframework.modulith.events.IncompleteEventPublications;

import java.time.Duration;
import java.time.Instant;

/** Giao lại các event mà listener chưa xử lý xong. Consumer phải idempotent. */
class IncompletePublicationResubmitter {

    static final int MAX_ATTEMPTS = 10;

    private static final Logger log = LoggerFactory.getLogger(IncompletePublicationResubmitter.class);

    private final IncompleteEventPublications publications;

    IncompletePublicationResubmitter(IncompleteEventPublications publications) {
        this.publications = publications;
    }

    void resubmitOlderThan(Duration age) {
        var threshold = Instant.now().minus(age);
        publications.resubmitIncompletePublications((EventPublication publication) -> {
            if (publication.getCompletionAttempts() >= MAX_ATTEMPTS) {
                // Giữ lại trong bảng để người vận hành xem và xử lý
                log.warn("Event publication {} đã lỗi {} lần, ngừng gửi lại",
                        publication.getIdentifier(), publication.getCompletionAttempts());
                return false;
            }
            return publication.getPublicationDate().isBefore(threshold);
        });
    }
}
