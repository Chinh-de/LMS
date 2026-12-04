package com.lms.domain.learning.enrollment;

import java.util.UUID;

/** Tình trạng xem một bài video. */
public record LessonWatch(UUID lessonId, WatchedSegments watched, int durationSeconds, int positionSeconds) {

    public int watchedPercent() {
        return (int) (watched.seconds() * 100L / durationSeconds);
    }
}
