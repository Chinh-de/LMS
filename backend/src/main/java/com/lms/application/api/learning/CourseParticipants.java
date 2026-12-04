package com.lms.application.api.learning;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Ai đang học khóa nào, cho module khác. */
public interface CourseParticipants {

    record StudentProgress(UUID studentId, int progressPercent, boolean completed) {}

    List<UUID> studentIds(UUID courseId);

    List<StudentProgress> progress(UUID courseId);

    /** Ngày đăng ký của những người đang học khóa. */
    List<Instant> enrollmentDates(UUID courseId);

    /** Đúng nếu người này đang học khóa và bài đang mở với họ. */
    boolean canOpenLesson(UUID userId, UUID courseId, UUID lessonId);
}
