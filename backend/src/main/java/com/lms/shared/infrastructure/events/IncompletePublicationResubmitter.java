package com.lms.shared.infrastructure.events;

import org.springframework.modulith.events.IncompleteEventPublications;

import java.time.Duration;

/** Giao lại các event mà listener chưa xử lý xong. Consumer phải idempotent. */
class IncompletePublicationResubmitter {

    private final IncompleteEventPublications publications;

    IncompletePublicationResubmitter(IncompleteEventPublications publications) {
        this.publications = publications;
    }

    void resubmitOlderThan(Duration age) {
        publications.resubmitIncompletePublicationsOlderThan(age);
    }
}
