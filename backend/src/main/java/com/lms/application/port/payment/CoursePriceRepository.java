package com.lms.application.port.payment;

import java.time.Instant;
import java.util.OptionalLong;
import java.util.UUID;

/** Giá khóa, VND. Chưa đặt giá thì rỗng, và được coi là miễn phí. */
public interface CoursePriceRepository {

    OptionalLong amountOf(UUID courseId);

    /** Ghi đè giá đã có hoặc thêm mới. */
    void save(UUID courseId, long amountVnd, Instant now);
}
