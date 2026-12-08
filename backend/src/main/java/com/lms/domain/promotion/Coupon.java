package com.lms.domain.promotion;

import com.lms.kernel.DomainException;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Aggregate root của một mã giảm giá. Mã lưu chữ hoa để so khớp không phân biệt hoa thường.
 * Lượt dùng nằm ngoài aggregate (ghi khi thanh toán xong), nên {@link #redeemableFor} nhận số lượt đã dùng.
 */
public class Coupon {

    private static final Pattern CODE = Pattern.compile("[A-Z0-9]{4,20}");

    private final UUID id;
    private final String code;
    private final DiscountType type;
    private final long value;
    private final Instant startsAt;
    private final Instant endsAt;
    private final Integer maxUses;
    private final UUID courseId;
    private final Long version;
    private boolean active;

    private Coupon(UUID id, String code, DiscountType type, long value, Instant startsAt, Instant endsAt,
                   Integer maxUses, UUID courseId, boolean active, Long version) {
        this.id = id;
        this.code = code;
        this.type = type;
        this.value = value;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.maxUses = maxUses;
        this.courseId = courseId;
        this.active = active;
        this.version = version;
    }

    /** {@code maxUses} null là không giới hạn; {@code courseId} null là áp dụng cho mọi khóa. */
    public static Coupon create(String code, DiscountType type, long value, Instant startsAt, Instant endsAt,
                                Integer maxUses, UUID courseId) {
        var normalized = normalize(code);
        if (normalized == null || !CODE.matcher(normalized).matches()) {
            throw new DomainException("invalid_coupon_code", "Mã dài 4-20 ký tự, chỉ gồm chữ và số");
        }
        if (type == null) {
            throw new DomainException("invalid_discount_type", "Loại giảm giá phải là PERCENT hoặc AMOUNT");
        }
        if (type == DiscountType.PERCENT && (value < 1 || value > 100)) {
            throw new DomainException("invalid_discount_value", "Phần trăm giảm phải từ 1 đến 100");
        }
        if (type == DiscountType.AMOUNT && value <= 0) {
            throw new DomainException("invalid_discount_value", "Số tiền giảm phải lớn hơn 0");
        }
        if (startsAt == null || endsAt == null || !endsAt.isAfter(startsAt)) {
            throw new DomainException("invalid_coupon_period", "Thời gian kết thúc phải sau thời gian bắt đầu");
        }
        if (maxUses != null && maxUses < 1) {
            throw new DomainException("invalid_max_uses", "Số lượt tối đa phải lớn hơn 0");
        }
        return new Coupon(UUID.randomUUID(), normalized, type, value, startsAt, endsAt, maxUses, courseId,
                true, null);
    }

    public static Coupon restore(UUID id, String code, DiscountType type, long value, Instant startsAt,
                                 Instant endsAt, Integer maxUses, UUID courseId, boolean active, Long version) {
        return new Coupon(id, code, type, value, startsAt, endsAt, maxUses, courseId, active, version);
    }

    /** Dạng dùng để lưu và tra cứu mã; null nếu không có mã. */
    public static String normalize(String code) {
        return code == null ? null : code.strip().toUpperCase(Locale.ROOT);
    }

    public void disable() {
        active = false;
    }

    /** Đang bật, trong thời gian [bắt đầu, kết thúc), còn lượt và đúng phạm vi khóa. */
    public boolean redeemableFor(UUID courseId, Instant now, long used) {
        return active
                && !now.isBefore(startsAt) && now.isBefore(endsAt)
                && (maxUses == null || used < maxUses)
                && (this.courseId == null || this.courseId.equals(courseId));
    }

    /** Số tiền giảm, không vượt giá; phần trăm làm tròn xuống. */
    public long discountOn(long priceVnd) {
        long discount = type == DiscountType.PERCENT ? priceVnd * value / 100 : value;
        return Math.min(discount, priceVnd);
    }

    public UUID id() {
        return id;
    }

    public String code() {
        return code;
    }

    public DiscountType type() {
        return type;
    }

    public long value() {
        return value;
    }

    public Instant startsAt() {
        return startsAt;
    }

    public Instant endsAt() {
        return endsAt;
    }

    public Integer maxUses() {
        return maxUses;
    }

    public UUID courseId() {
        return courseId;
    }

    public boolean active() {
        return active;
    }

    public Long version() {
        return version;
    }
}
