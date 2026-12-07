package com.lms.infrastructure.persistence.payment;

import com.lms.domain.payment.Order;
import com.lms.domain.payment.OrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "orders")
class OrderJpaEntity {

    @Id
    private UUID id;
    @Column(name = "user_id")
    private UUID userId;
    @Column(name = "course_id")
    private UUID courseId;
    @Column(name = "price_vnd")
    private long priceVnd;
    @Column(name = "discount_vnd")
    private long discountVnd;
    @Column(name = "amount_vnd")
    private long amountVnd;
    @Column(name = "coupon_code")
    private String couponCode;
    @Enumerated(EnumType.STRING)
    private OrderStatus status;
    private String gateway;
    @Column(name = "gateway_ref")
    private String gatewayRef;
    @Column(name = "created_at")
    private Instant createdAt;
    @Column(name = "paid_at")
    private Instant paidAt;
    @Version
    private Long version;

    protected OrderJpaEntity() {
    }

    /** Đơn mới: để version rỗng cho JPA tự thêm (persist) thay vì coi là bản đã tách. */
    static OrderJpaEntity forInsert(Order order) {
        var entity = from(order);
        entity.version = null;
        return entity;
    }

    static OrderJpaEntity from(Order order) {
        var entity = new OrderJpaEntity();
        entity.id = order.id();
        entity.userId = order.userId();
        entity.courseId = order.courseId();
        entity.priceVnd = order.priceVnd();
        entity.discountVnd = order.discountVnd();
        entity.amountVnd = order.amountVnd();
        entity.couponCode = order.couponCode();
        entity.status = order.status();
        entity.gateway = order.gateway();
        entity.gatewayRef = order.gatewayRef();
        entity.createdAt = order.createdAt();
        entity.paidAt = order.paidAt();
        entity.version = order.version();
        return entity;
    }

    Order toDomain() {
        return Order.restore(id, userId, courseId, priceVnd, discountVnd, amountVnd, couponCode, status,
                gateway, gatewayRef, createdAt, paidAt, version);
    }
}
