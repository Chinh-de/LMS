package com.lms.domain.payment;

/** Vòng đời của đơn: PENDING sang PAID, FAILED hoặc EXPIRED. */
public enum OrderStatus {
    PENDING, PAID, FAILED, EXPIRED
}
