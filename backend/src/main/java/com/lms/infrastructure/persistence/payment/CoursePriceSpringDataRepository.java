package com.lms.infrastructure.persistence.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

interface CoursePriceSpringDataRepository extends JpaRepository<CoursePriceJpaEntity, UUID> {

    /** Upsert một câu để hai lần đặt giá cùng lúc không va nhau ở khóa chính. */
    @Modifying(clearAutomatically = true)
    @Query(value = """
            insert into course_prices (course_id, amount_vnd, updated_at) values (:courseId, :amount, :now)
            on conflict (course_id) do update set amount_vnd = excluded.amount_vnd, updated_at = excluded.updated_at
            """, nativeQuery = true)
    void upsert(@Param("courseId") UUID courseId, @Param("amount") long amount, @Param("now") Instant now);
}
