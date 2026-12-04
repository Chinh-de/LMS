package com.lms.application.usecase.learning;

import java.util.UUID;

/** Có hai cài đặt: use case nghiệp vụ và lớp bọc thử lại khi xung đột phiên bản. */
public interface CompleteLesson {

    record Command(UUID studentId, UUID enrollmentId, UUID lessonId) {}

    record Result(int progressPercent) {}

    Result execute(Command command);
}
