package com.lms.application.port.engagement;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Số liệu các khóa một giảng viên dạy, mỗi hàm một lần truy vấn dù dạy bao nhiêu khóa. */
public interface TeachingStatistics {

    /** {@code students}: số người đang học (chưa hủy đăng ký). */
    record TaughtCourse(UUID courseId, String title, boolean published, int students) {}

    /** Khóa mà người này là giảng viên (không tính khóa chỉ làm trợ giảng). */
    List<TaughtCourse> courses(UUID instructorId);

    /** Số học viên khác nhau đang học ít nhất một khóa của giảng viên. */
    int distinctStudents(UUID instructorId);

    /** Ngày đăng ký của các lượt đang học trong khóa của giảng viên, từ {@code since}. */
    List<Instant> enrollmentDatesSince(UUID instructorId, Instant since);
}
