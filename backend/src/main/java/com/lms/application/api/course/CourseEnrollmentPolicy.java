package com.lms.application.api.course;

import java.util.UUID;

public interface CourseEnrollmentPolicy {

    /** Đúng nếu khóa không cần mã, hoặc {@code code} khớp mã lớp (không phân biệt hoa thường). */
    boolean admits(UUID courseId, String code);
}
