package com.lms.learning.application.usecase;

import java.util.UUID;

/** Học viên tự đăng ký một khóa. */
public interface Enroll {

    /** {@code code} là mã lớp, có thể null. */
    record Command(UUID studentId, UUID courseId, String code) {}

    /** Trả về id của lượt đăng ký. */
    UUID execute(Command command);
}
