package com.lms.learning.contracts;

import java.util.List;
import java.util.UUID;

/** Ai đang học khóa nào, cho module khác. */
public interface CourseParticipants {

    List<UUID> studentIds(UUID courseId);

    /** Đúng nếu người này đang học khóa và bài đang mở với họ. */
    boolean canOpenLesson(UUID userId, UUID courseId, UUID lessonId);
}
