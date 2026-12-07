package com.lms.application.usecase.payment;

import java.util.UUID;

/** Người quản lý khóa (INSTRUCTOR) đặt giá. 0 là miễn phí; khác 0 thì từ 10.000 VND. */
public interface SetCoursePrice {

    record Command(UUID actorId, UUID courseId, long amountVnd) {}

    /** Trả giá đã lưu. */
    long execute(Command command);
}
