package com.lms.course.domain.content;

import java.util.Map;

/** Quy tắc dữ liệu của một loại bài. Thêm loại mới: viết class mới và đăng ký vào {@link LessonTypes}. */
public interface LessonType {

    String code();

    /** Kiểm tra và trả về dữ liệu đã chuẩn hóa, chỉ gồm các khóa loại này dùng. */
    Map<String, String> validate(Map<String, String> data);
}
