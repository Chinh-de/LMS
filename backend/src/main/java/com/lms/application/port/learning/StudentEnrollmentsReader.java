package com.lms.application.port.learning;

import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.time.Instant;
import java.util.UUID;

/** Đọc các khóa học viên đang học kèm tên khóa và số bài, trong một lần truy vấn. */
public interface StudentEnrollmentsReader {

    /**
     * {@code courseLessons}: số bài còn hiệu lực nếu khóa đang xuất bản, ngược lại 0.
     * {@code doneLessons}: số bài trong đó học viên đã học xong. Khóa không còn thì {@code title} rỗng.
     */
    record Row(UUID enrollmentId, UUID courseId, String title, boolean published, boolean completed,
               long courseLessons, long doneLessons, Instant lastActivityAt) {}

    /** Lượt đang học, hoạt động gần nhất đứng trước. */
    PageResult<Row> findByStudent(UUID studentId, PageQuery page);
}
