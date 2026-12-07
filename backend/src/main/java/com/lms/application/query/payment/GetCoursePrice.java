package com.lms.application.query.payment;

import java.util.UUID;

/** Giá khóa cho mọi người xem, kể cả khách. Chưa đặt giá thì 0. */
public interface GetCoursePrice {

    long execute(UUID courseId);
}
