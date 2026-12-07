package com.lms.domain.payment;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Đơn mua một khóa. Số tiền đã được tính ở server khi tạo đơn: {@code amountVnd = priceVnd - discountVnd}.
 * Lát persistence chỉ dùng {@link #restore} và các hàm đọc.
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

    /** Đơn mới: PENDING, hoặc PAID ngay khi số tiền phải trả là 0. */
    public static Order create(UUID userId, UUID courseId, long priceVnd, long discountVnd, String couponCode,
                               String gateway, Clock clock) {
        var order = new Order(UUID.randomUUID(), userId, courseId, priceVnd, discountVnd, priceVnd - discountVnd,
                couponCode, OrderStatus.PENDING, gateway, null, clock.instant(), null, 0);
        if (order.amountVnd == 0) {
            order.markPaid(clock);
        }
        return order;
    }

    /** Dựng lại từ nơi lưu; không kiểm luật. */
    public static Order restore(UUID id, UUID userId, UUID courseId, long priceVnd, long discountVnd,
                                long amountVnd, String couponCode, OrderStatus status, String gateway,
                                String gatewayRef, Instant createdAt, Instant paidAt, long version) {
        return new Order(id, userId, courseId, priceVnd, discountVnd, amountVnd, couponCode, status,
                gateway, gatewayRef, createdAt, paidAt, version);
    }

    /** Hết hạn xử lý lười: PENDING quá 30 phút thì tính là EXPIRED, không cần scheduler. */
    public OrderStatus statusAt(Instant now) {
        boolean due = !now.isBefore(createdAt.plus(EXPIRY_MINUTES, ChronoUnit.MINUTES));
        return status == OrderStatus.PENDING && due ? OrderStatus.EXPIRED : status;
    }

    public void expireIfDue(Clock clock) {
        status = statusAt(clock.instant());
    }

    /** Đổi mã giảm giá: đơn PENDING cũ thành EXPIRED. */
    public void expire() {
        if (status == OrderStatus.PENDING) {
            status = OrderStatus.EXPIRED;
        }
    }

    public void attachSession(String gatewayRef) {
        this.gatewayRef = gatewayRef;
    }

    /** Tiền đã trả nên đơn EXPIRED vẫn ghi PAID. Trả false nếu đơn không đổi (đã PAID hoặc FAILED). */
    public boolean markPaid(Clock clock) {
        if (status == OrderStatus.PAID || status == OrderStatus.FAILED) {
            return false;
        }
        status = OrderStatus.PAID;
        paidAt = clock.instant();
        return true;
    }

    /** Cổng báo thất bại: chỉ đơn còn PENDING mới thành FAILED. */
    public void markFailed() {
        if (status == OrderStatus.PENDING) {
            status = OrderStatus.FAILED;
        }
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
