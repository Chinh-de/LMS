package com.lms.domain.payment;

import java.time.Instant;
import java.util.UUID;

/**
 * Đơn mua một khóa. Số tiền đã được tính ở server khi tạo đơn: {@code amountVnd = priceVnd - discountVnd}.
 * Hành vi (tạo, ghi nhận thanh toán, hết hạn) được thêm ở lát domain; lát persistence chỉ dùng {@link #restore}
 * và các hàm đọc.
 */
public class Order {

    public static final long EXPIRY_MINUTES = 30;

    private final UUID id;
    private final UUID userId;
    private final UUID courseId;
    private final long priceVnd;
    private final long discountVnd;
    private final long amountVnd;
    private final String couponCode;
    private OrderStatus status;
    private final String gateway;
    private String gatewayRef;
    private final Instant createdAt;
    private Instant paidAt;
    private final long version;

    private Order(UUID id, UUID userId, UUID courseId, long priceVnd, long discountVnd, long amountVnd,
                  String couponCode, OrderStatus status, String gateway, String gatewayRef,
                  Instant createdAt, Instant paidAt, long version) {
        this.id = id;
        this.userId = userId;
        this.courseId = courseId;
        this.priceVnd = priceVnd;
        this.discountVnd = discountVnd;
        this.amountVnd = amountVnd;
        this.couponCode = couponCode;
        this.status = status;
        this.gateway = gateway;
        this.gatewayRef = gatewayRef;
        this.createdAt = createdAt;
        this.paidAt = paidAt;
        this.version = version;
    }

    /** Dựng lại từ nơi lưu; không kiểm luật. */
    public static Order restore(UUID id, UUID userId, UUID courseId, long priceVnd, long discountVnd,
                                long amountVnd, String couponCode, OrderStatus status, String gateway,
                                String gatewayRef, Instant createdAt, Instant paidAt, long version) {
        return new Order(id, userId, courseId, priceVnd, discountVnd, amountVnd, couponCode, status,
                gateway, gatewayRef, createdAt, paidAt, version);
    }

    public UUID id() { return id; }
    public UUID userId() { return userId; }
    public UUID courseId() { return courseId; }
    public long priceVnd() { return priceVnd; }
    public long discountVnd() { return discountVnd; }
    public long amountVnd() { return amountVnd; }
    /** Null nếu đơn không dùng mã. */
    public String couponCode() { return couponCode; }
    public OrderStatus status() { return status; }
    public String gateway() { return gateway; }
    /** Mã phiên bên cổng; null cho đến khi tạo phiên. */
    public String gatewayRef() { return gatewayRef; }
    public Instant createdAt() { return createdAt; }
    /** Null cho đến khi đơn thành PAID. */
    public Instant paidAt() { return paidAt; }
    public long version() { return version; }
}
