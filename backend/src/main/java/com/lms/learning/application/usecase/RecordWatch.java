package com.lms.learning.application.usecase;

import java.util.List;
import java.util.UUID;

/** Có hai cài đặt: use case nghiệp vụ và lớp bọc thử lại khi xung đột phiên bản. */
public interface RecordWatch {

    /** Đoạn video đã xem, tính bằng giây. */
    record Segment(int from, int to) {}

    record Command(UUID studentId, UUID enrollmentId, UUID lessonId, int durationSeconds,
                   int positionSeconds, List<Segment> segments) {}

    record Result(int watchedPercent, int positionSeconds, boolean completed, int progressPercent) {}

    Result execute(Command command);
}
