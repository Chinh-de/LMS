package com.lms.infrastructure.persistence.payment;

import com.lms.application.port.payment.CoursePriceRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.OptionalLong;
import java.util.UUID;

@Repository
class JpaCoursePriceRepository implements CoursePriceRepository {

    private final CoursePriceSpringDataRepository jpa;

    JpaCoursePriceRepository(CoursePriceSpringDataRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public OptionalLong amountOf(UUID courseId) {
        return jpa.findById(courseId)
                .map(price -> OptionalLong.of(price.amountVnd()))
                .orElseGet(OptionalLong::empty);
    }

    @Override
    @Transactional
    public void save(UUID courseId, long amountVnd, Instant now) {
        jpa.upsert(courseId, amountVnd, now);
    }
}
