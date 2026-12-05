package com.lms.application.port.promotion;

import com.lms.domain.promotion.Coupon;
import com.lms.kernel.ConflictException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Fake trong bộ nhớ cho unit test của promotion: mã và lượt dùng. */
public final class InMemoryPromotionStore implements CouponRepository, RedemptionRepository {

    private record Use(UUID orderId, UUID couponId, UUID userId) {}

    private final Map<UUID, Coupon> coupons = new LinkedHashMap<>();
    private final List<Use> uses = new ArrayList<>();

    /** Ghi sẵn một lượt dùng để dựng tình huống. */
    public void redeem(UUID couponId, UUID userId) {
        uses.add(new Use(UUID.randomUUID(), couponId, userId));
    }

    @Override
    public void add(Redemption redemption) {
        if (uses.stream().noneMatch(u -> u.orderId().equals(redemption.orderId()))) {
            uses.add(new Use(redemption.orderId(), redemption.couponId(), redemption.userId()));
        }
    }

    @Override
    public Optional<Coupon> findById(UUID id) {
        return Optional.ofNullable(coupons.get(id));
    }

    @Override
    public Optional<Coupon> findByCode(String code) {
        return coupons.values().stream().filter(c -> c.code().equals(code)).findFirst();
    }

    @Override
    public boolean existsByCode(String code) {
        return findByCode(code).isPresent();
    }

    @Override
    public void add(Coupon coupon) {
        if (existsByCode(coupon.code())) {
            throw new ConflictException("coupon_code_taken", "Mã đã tồn tại");
        }
        coupons.put(coupon.id(), coupon);
    }

    @Override
    public void save(Coupon coupon) {
        coupons.put(coupon.id(), coupon);
    }

    @Override
    public PageResult<Listed> list(PageQuery page) {
        var all = new ArrayList<>(coupons.values());
        var items = all.stream()
                .skip((long) page.page() * page.size())
                .limit(page.size())
                .map(c -> new Listed(c, countByCoupon(c.id())))
                .toList();
        return new PageResult<>(items, page.page(), page.size(), all.size());
    }

    @Override
    public long countByCoupon(UUID couponId) {
        return uses.stream().filter(u -> u.couponId().equals(couponId)).count();
    }

    @Override
    public boolean hasRedeemed(UUID couponId, UUID userId) {
        return uses.stream().anyMatch(u -> u.couponId().equals(couponId) && u.userId().equals(userId));
    }
}
