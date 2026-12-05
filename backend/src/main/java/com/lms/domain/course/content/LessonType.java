package com.lms.domain.course.content;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Quy tắc dữ liệu của một loại bài. Thêm loại mới: viết class mới và đăng ký vào {@link LessonTypes}. */
public interface LessonType {

    String code();

    /** Kiểm tra và trả về dữ liệu đã chuẩn hóa, chỉ gồm các khóa loại này dùng. */
    Map<String, String> validate(Map<String, String> data);

    /** File mà bài dùng, để kiểm tra quyền dùng file trước khi lưu. {@code data} đã qua {@link #validate}. */
    default Optional<AssetReference> asset(Map<String, String> data) {
        return Optional.empty();
    }

    /** Bài kiểm tra mà bài dùng. {@code data} đã qua {@link #validate}. */
    default Optional<UUID> quiz(Map<String, String> data) {
        return Optional.empty();
    }
}
