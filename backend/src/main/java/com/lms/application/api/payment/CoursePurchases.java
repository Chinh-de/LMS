package com.lms.application.api.payment;

import java.util.UUID;

/** Khóa nào phải trả tiền và ai đã trả. Learning hỏi trước khi cho tự đăng ký. */
public interface CoursePurchases {

    boolean requiresPayment(UUID courseId);

    boolean hasPaid(UUID userId, UUID courseId);
}
