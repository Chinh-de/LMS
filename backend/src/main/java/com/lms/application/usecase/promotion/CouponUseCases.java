package com.lms.application.usecase.promotion;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.port.promotion.CouponRepository;
import com.lms.application.port.promotion.RedemptionRepository;
import com.lms.application.shared.UnitOfWork;
import com.lms.domain.promotion.Coupon;
import com.lms.domain.promotion.DiscountType;
import com.lms.kernel.ConflictException;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import com.lms.kernel.Permission;

import java.util.List;
import java.util.UUID;

public class CouponUseCases implements ManageCoupons {

    private final CouponRepository coupons;
    private final RedemptionRepository redemptions;
    private final CourseSummaryQuery courses;
    private final UnitOfWork unitOfWork;
    private final UserPermissions permissions;

    public CouponUseCases(CouponRepository coupons, RedemptionRepository redemptions, CourseSummaryQuery courses,
                          UnitOfWork unitOfWork, UserPermissions permissions) {
        this.coupons = coupons;
        this.redemptions = redemptions;
        this.courses = courses;
        this.unitOfWork = unitOfWork;
        this.permissions = permissions;
    }

    @Override
    public CouponView create(CreateCommand command) {
        return unitOfWork.execute(() -> {
            requireManager(command.actorId());
            if (command.courseId() != null && courses.summaries(List.of(command.courseId())).isEmpty()) {
                throw new NotFoundException("course_not_found", "Không tìm thấy khóa học");
            }
            var coupon = Coupon.create(command.code(), type(command.type()), command.value(), command.startsAt(),
                    command.endsAt(), command.maxUses(), command.courseId());
            if (coupons.existsByCode(coupon.code())) {
                throw new ConflictException("coupon_code_taken", "Mã " + coupon.code() + " đã tồn tại");
            }
            coupons.add(coupon);
            return view(coupon, 0);
        });
    }

    @Override
    public CouponView disable(UUID actorId, UUID couponId) {
        return unitOfWork.execute(() -> {
            requireManager(actorId);
            var coupon = coupons.findById(couponId)
                    .orElseThrow(() -> new NotFoundException("coupon_not_found", "Không tìm thấy mã giảm giá"));
            coupon.disable();
            coupons.save(coupon);
            return view(coupon, redemptions.countByCoupon(couponId));
        });
    }

    @Override
    public PageResult<CouponView> list(UUID actorId, PageQuery page) {
        requireManager(actorId);
        var found = coupons.list(page);
        return new PageResult<>(found.items().stream().map(l -> view(l.coupon(), l.used())).toList(),
                found.page(), found.size(), found.total());
    }

    private void requireManager(UUID actorId) {
        if (!permissions.allows(actorId, Permission.PROMOTION_MANAGE)) {
            throw new ForbiddenException("promotion_manage_required", "Bạn không có quyền quản lý mã giảm giá");
        }
    }

    private static DiscountType type(String type) {
        if (type != null) {
            for (var candidate : DiscountType.values()) {
                if (candidate.name().equals(type)) {
                    return candidate;
                }
            }
        }
        throw new DomainException("invalid_discount_type", "Loại giảm giá phải là PERCENT hoặc AMOUNT");
    }

    private static CouponView view(Coupon coupon, long used) {
        return new CouponView(coupon.id(), coupon.code(), coupon.type().name(), coupon.value(), coupon.startsAt(),
                coupon.endsAt(), coupon.maxUses(), coupon.courseId(), coupon.active(), used);
    }
}
