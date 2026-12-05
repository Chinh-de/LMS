package com.lms.domain.review;

/** Tổng hợp điểm trung bình (1 chữ số thập phân) và số đánh giá hiển thị. */
public record RatingSummary(double average, long count) {

    public static RatingSummary of(double rawAverage, long count) {
        if (count <= 0) return new RatingSummary(0.0, 0);
        return new RatingSummary(Math.round(rawAverage * 10.0) / 10.0, count);
    }
}
