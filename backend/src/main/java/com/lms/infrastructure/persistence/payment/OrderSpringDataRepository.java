package com.lms.infrastructure.persistence.payment;

import com.lms.domain.payment.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface OrderSpringDataRepository extends JpaRepository<OrderJpaEntity, UUID> {

    Optional<OrderJpaEntity> findByUserIdAndCourseIdAndStatus(UUID userId, UUID courseId, OrderStatus status);

    boolean existsByUserIdAndCourseIdAndStatus(UUID userId, UUID courseId, OrderStatus status);

    Page<OrderJpaEntity> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable page);
}
