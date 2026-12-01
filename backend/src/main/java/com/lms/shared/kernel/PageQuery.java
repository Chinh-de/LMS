package com.lms.shared.kernel;

/** Tham số phân trang đã được đưa về khoảng hợp lệ. */
public record PageQuery(int page, int size) {

    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    public PageQuery {
        page = Math.max(page, 0);
        size = size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
    }
}
