package com.lms.application.api.assessment;

import java.util.UUID;

/** Đảo phụ thuộc: learning biết ai đang học khóa nào. */
public interface CourseStudents {

    /** Đúng nếu khóa đã xuất bản và người này đã đăng ký. */
    boolean isStudent(UUID userId, UUID courseId);
}
