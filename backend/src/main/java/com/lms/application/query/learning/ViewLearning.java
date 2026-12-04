package com.lms.application.query.learning;

import com.lms.application.api.course.LessonContentQuery.LessonDetail;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Trang học: lộ trình kèm trạng thái, và nội dung của một bài đang mở. */
public interface ViewLearning {

    enum LockReason { NOT_YET_OPEN, PREVIOUS_NOT_COMPLETED }

    /** {@code lockReason} null: học được. {@code positionSeconds}: vị trí xem tiếp. */
    record LessonStatus(UUID lessonId, int position, String title, UUID sectionId,
                        String sectionTitle, String type, Instant availableFrom, boolean completed,
                        LockReason lockReason, int watchedPercent, int positionSeconds) {}

    record Page(UUID enrollmentId, UUID courseId, String title, int progressPercent,
                boolean completed, List<LessonStatus> lessons) {}

    Page page(UUID studentId, UUID courseId);

    LessonDetail lesson(UUID studentId, UUID courseId, UUID lessonId);
}
