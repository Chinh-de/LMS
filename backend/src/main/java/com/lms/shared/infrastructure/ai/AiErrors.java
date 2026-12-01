package com.lms.shared.infrastructure.ai;

import com.lms.shared.kernel.DomainException;

/** Lỗi giống nhau cho mọi nhà cung cấp, để giao diện không phải biết đang dùng bên nào. */
final class AiErrors {

    private AiErrors() {
    }

    static DomainException failed() {
        return new DomainException("ai_failed", "Dịch vụ AI đang lỗi, hãy thử lại sau");
    }

    static DomainException refused() {
        return new DomainException("ai_refused", "Dịch vụ AI từ chối nội dung này");
    }

    static DomainException incomplete() {
        return new DomainException("ai_incomplete", "Nội dung quá dài nên kết quả bị cắt, hãy rút gọn");
    }
}
