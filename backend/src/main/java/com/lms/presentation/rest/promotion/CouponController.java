package com.lms.presentation.rest.promotion;

import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.application.usecase.promotion.ManageCoupons;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/** Quản lý mã giảm giá; quyền {@code PROMOTION_MANAGE} kiểm tra trong use case. */
@RestController
@RequestMapping("/api/v1/coupons")
class CouponController {

    /** {@code type} là PERCENT hoặc AMOUNT; độ dài mã, mức giảm và thời gian do use case kiểm tra. */
    record CreateCouponRequest(@NotBlank @Size(max = 20) String code, @NotBlank String type, long value,
                               @NotNull Instant startsAt, @NotNull Instant endsAt, Integer maxUses,
                               UUID courseId) {}

    record CouponResponse(UUID id, String code, String type, long value, Instant startsAt, Instant endsAt,
                          Integer maxUses, UUID courseId, boolean active, long used) {}

    private final ManageCoupons coupons;
    private final CurrentUserProvider currentUser;

    CouponController(ManageCoupons coupons, CurrentUserProvider currentUser) {
        this.coupons = coupons;
        this.currentUser = currentUser;
    }

    @GetMapping
    PageResult<CouponResponse> list(@RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        var found = coupons.list(currentUser.require().id(), new PageQuery(page, size));
        return new PageResult<>(found.items().stream().map(CouponController::response).toList(),
                found.page(), found.size(), found.total());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CouponResponse create(@Valid @RequestBody CreateCouponRequest request) {
        return response(coupons.create(new ManageCoupons.CreateCommand(currentUser.require().id(),
                request.code(), request.type(), request.value(), request.startsAt(), request.endsAt(),
                request.maxUses(), request.courseId())));
    }

    @PostMapping("/{couponId}/disable")
    CouponResponse disable(@PathVariable UUID couponId) {
        return response(coupons.disable(currentUser.require().id(), couponId));
    }

    private static CouponResponse response(ManageCoupons.CouponView coupon) {
        return new CouponResponse(coupon.id(), coupon.code(), coupon.type(), coupon.value(), coupon.startsAt(),
                coupon.endsAt(), coupon.maxUses(), coupon.courseId(), coupon.active(), coupon.used());
    }
}
