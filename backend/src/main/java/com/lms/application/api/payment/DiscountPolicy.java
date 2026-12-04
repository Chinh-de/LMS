package com.lms.application.api.payment;

import java.util.Optional;
import java.util.UUID;

/**
 * Đảo phụ thuộc: promotion phụ thuộc payment (nghe {@link PaymentSucceeded}), nên payment khai báo
 * câu hỏi và promotion trả lời. Chỉ đọc; lượt dùng mã được ghi khi promotion nghe event.
 */
public interface DiscountPolicy {

    record Discount(String code, long amountVnd) {}

    /** Rỗng nếu mã không tồn tại, hết hạn, hết lượt hoặc không áp dụng cho người hay khóa này. */
    Optional<Discount> discountFor(String code, UUID userId, UUID courseId, long priceVnd);
}
