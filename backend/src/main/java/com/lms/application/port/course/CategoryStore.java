package com.lms.application.port.course;

import java.util.List;
import java.util.UUID;

/** Danh mục chỉ là dữ liệu tham chiếu, không có quy tắc nghiệp vụ riêng. */
public interface CategoryStore {

    record Category(UUID id, String name) {}

    List<Category> all();

    boolean exists(UUID id);

    /** Ném ConflictException nếu trùng tên. */
    void add(Category category);

    /** Khóa đang thuộc danh mục này trở thành chưa phân loại. */
    void delete(UUID id);
}
