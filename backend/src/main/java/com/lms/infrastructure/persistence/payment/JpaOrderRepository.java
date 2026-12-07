package com.lms.infrastructure.persistence.payment;

import com.lms.application.port.payment.OrderRepository;
import com.lms.domain.payment.Order;
import com.lms.domain.payment.OrderStatus;
import com.lms.kernel.ConflictException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
class JpaOrderRepository implements OrderRepository {

    private final OrderSpringDataRepository jpa;

    JpaOrderRepository(OrderSpringDataRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findById(UUID id) {
        return jpa.findById(id).map(OrderJpaEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findPending(UUID userId, UUID courseId) {
        return jpa.findByUserIdAndCourseIdAndStatus(userId, courseId, OrderStatus.PENDING)
                .map(OrderJpaEntity::toDomain);
    }

    @Override
    public boolean existsPaid(UUID userId, UUID courseId) {
        return jpa.existsByUserIdAndCourseIdAndStatus(userId, courseId, OrderStatus.PAID);
    }

    @Override
    public void add(Order order) {
        try {
            // Ghi ngay để unique PENDING báo lỗi tại đây, không đợi đến lúc commit
            jpa.saveAndFlush(OrderJpaEntity.forInsert(order));
        } catch (DataIntegrityViolationException duplicate) {
            throw new ConflictException("order_pending", "Bạn đã có đơn đang chờ thanh toán cho khóa này");
        }
    }

    @Override
    public void save(Order order) {
        // Phiên bản cũ thì ném OptimisticLockingFailureException; ApiExceptionHandler đổi thành 409
        jpa.saveAndFlush(OrderJpaEntity.from(order));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Order> findByUser(UUID userId, PageQuery page) {
        var found = jpa.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page.page(), page.size()));
        return new PageResult<>(found.map(OrderJpaEntity::toDomain).getContent(), page.page(), page.size(),
                found.getTotalElements());
    }
}
