package com.lms.infrastructure.persistence.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "course_prices")
class CoursePriceJpaEntity {

    @Id
    @Column(name = "course_id")
    private UUID courseId;
    @Column(name = "amount_vnd")
    private long amountVnd;
    @Column(name = "updated_at")
    private Instant updatedAt;

    protected CoursePriceJpaEntity() {
    }

    long amountVnd() {
        return amountVnd;
    }
}
