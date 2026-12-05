package com.lms.application.api.assessment;

import java.util.List;
import java.util.UUID;

/** Đảo phụ thuộc: learning biết ai đang học khóa nào. */
public interface CourseStudents {

    /** Đúng nếu khóa đã xuất bản và người này đã đăng ký. */
    boolean isStudent(UUID userId, UUID courseId);

    /** Học viên đang học khóa, không gồm người đã hủy đăng ký. */
    List<UUID> studentIds(UUID courseId);
}
