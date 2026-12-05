package com.lms.domain.promotion;

import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CouponTest {

    private static final Instant START = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant END = Instant.parse("2026-12-31T00:00:00Z");
    private static final Instant DURING = Instant.parse("2026-12-10T00:00:00Z");

    private static Coupon percent(long value) {
        return Coupon.create("SALE10", DiscountType.PERCENT, value, START, END, null, null);
    }

    private static Coupon amount(long value) {
        return Coupon.create("GIAM50K", DiscountType.AMOUNT, value, START, END, null, null);
    }

    // Luật 1: mã 4-20 ký tự chữ và số, không phân biệt hoa thường

    @Test
    void codeIsStoredInUpperCase() {
        var coupon = Coupon.create(" sale10 ", DiscountType.PERCENT, 10, START, END, null, null);

        assertThat(coupon.code()).isEqualTo("SALE10");
        assertThat(coupon.active()).isTrue();
    }

    @Test
    void normalizeMatchesCodesRegardlessOfCase() {
        assertThat(Coupon.normalize(" Sale10 ")).isEqualTo("SALE10");
        assertThat(Coupon.normalize(null)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABC", "ABCDEFGHIJKLMNOPQRSTU", "SALE-10", "GIẢM10", "SALE 10", ""})
    void rejectsInvalidCodes(String code) {
        assertThatThrownBy(() -> Coupon.create(code, DiscountType.PERCENT, 10, START, END, null, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_coupon_code");
    }

    @Test
    void rejectsMissingCode() {
        assertThatThrownBy(() -> Coupon.create(null, DiscountType.PERCENT, 10, START, END, null, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_coupon_code");
    }

    // Luật 2: PERCENT 1-100, AMOUNT > 0, không vượt giá, phần trăm làm tròn xuống

    @ParameterizedTest
    @ValueSource(longs = {0, 101, -5})
    void rejectsPercentOutsideOneToHundred(long value) {
        assertThatThrownBy(() -> percent(value))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_discount_value");
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1000})
    void rejectsNonPositiveAmount(long value) {
        assertThatThrownBy(() -> amount(value))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_discount_value");
    }

    @Test
    void rejectsMissingType() {
        assertThatThrownBy(() -> Coupon.create("SALE10", null, 10, START, END, null, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_discount_type");
    }

    @Test
    void percentDiscountIsRoundedDown() {
        assertThat(percent(15).discountOn(99_999)).isEqualTo(14_999);
    }

    @Test
    void hundredPercentEqualsPrice() {
        assertThat(percent(100).discountOn(500_000)).isEqualTo(500_000);
    }

    @Test
    void amountDiscountNeverExceedsPrice() {
        assertThat(amount(50_000).discountOn(200_000)).isEqualTo(50_000);
        assertThat(amount(50_000).discountOn(30_000)).isEqualTo(30_000);
    }

    // Luật 3: thời gian, lượt tối đa, phạm vi khóa

    @Test
    void rejectsPeriodThatDoesNotEndAfterItStarts() {
        assertThatThrownBy(() -> Coupon.create("SALE10", DiscountType.PERCENT, 10, END, START, null, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_coupon_period");
        assertThatThrownBy(() -> Coupon.create("SALE10", DiscountType.PERCENT, 10, START, START, null, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_coupon_period");
        assertThatThrownBy(() -> Coupon.create("SALE10", DiscountType.PERCENT, 10, null, END, null, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_coupon_period");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveMaxUses(int maxUses) {
        assertThatThrownBy(() -> Coupon.create("SALE10", DiscountType.PERCENT, 10, START, END, maxUses, null))
                .isInstanceOf(DomainException.class)
                .extracting("code").isEqualTo("invalid_max_uses");
    }

    @Test
    void redeemableOnlyWithinPeriod() {
        var coupon = percent(10);

        assertThat(coupon.redeemableFor(UUID.randomUUID(), START, 0)).isTrue();
        assertThat(coupon.redeemableFor(UUID.randomUUID(), DURING, 0)).isTrue();
        assertThat(coupon.redeemableFor(UUID.randomUUID(), START.minus(Duration.ofSeconds(1)), 0)).isFalse();
        assertThat(coupon.redeemableFor(UUID.randomUUID(), END, 0)).isFalse();
    }

    @Test
    void notRedeemableOnceMaxUsesReached() {
        var coupon = Coupon.create("SALE10", DiscountType.PERCENT, 10, START, END, 2, null);

        assertThat(coupon.redeemableFor(UUID.randomUUID(), DURING, 1)).isTrue();
        assertThat(coupon.redeemableFor(UUID.randomUUID(), DURING, 2)).isFalse();
    }

    @Test
    void unlimitedWhenMaxUsesIsEmpty() {
        assertThat(percent(10).redeemableFor(UUID.randomUUID(), DURING, 1_000_000)).isTrue();
    }

    @Test
    void courseScopedCouponOnlyAppliesToThatCourse() {
        var course = UUID.randomUUID();
        var coupon = Coupon.create("SALE10", DiscountType.PERCENT, 10, START, END, null, course);

        assertThat(coupon.redeemableFor(course, DURING, 0)).isTrue();
        assertThat(coupon.redeemableFor(UUID.randomUUID(), DURING, 0)).isFalse();
    }

    // Luật 1: tắt mã

    @Test
    void disabledCouponIsNotRedeemable() {
        var coupon = percent(10);

        coupon.disable();

        assertThat(coupon.active()).isFalse();
        assertThat(coupon.redeemableFor(UUID.randomUUID(), DURING, 0)).isFalse();
    }
}
