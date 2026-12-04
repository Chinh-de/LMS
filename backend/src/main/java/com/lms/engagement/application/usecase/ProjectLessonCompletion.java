package com.lms.engagement.application.usecase;

import java.util.UUID;

/** Cộng một lượt hoàn thành bài vào số liệu khóa. */
public interface ProjectLessonCompletion {

    void execute(UUID eventId, UUID courseId);
}
