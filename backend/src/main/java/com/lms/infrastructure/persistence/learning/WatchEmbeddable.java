package com.lms.infrastructure.persistence.learning;

import com.lms.domain.learning.enrollment.LessonWatch;
import com.lms.domain.learning.enrollment.WatchedSegments;
import com.lms.domain.learning.enrollment.WatchedSegments.Segment;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Collectors;

/** Các đoạn lưu dạng "0-40,50-60": luôn được đọc và ghi cả cụm. */
@Embeddable
record WatchEmbeddable(
        @Column(name = "lesson_id") UUID lessonId,
        @Column(name = "duration_seconds") int durationSeconds,
        @Column(name = "position_seconds") int positionSeconds,
        @Column(name = "segments") String segments) {

    static WatchEmbeddable from(LessonWatch watch) {
        return new WatchEmbeddable(watch.lessonId(), watch.durationSeconds(), watch.positionSeconds(),
                watch.watched().segments().stream()
                        .map(s -> s.from() + "-" + s.to())
                        .collect(Collectors.joining(",")));
    }

    LessonWatch toDomain() {
        var parsed = Arrays.stream(segments.split(","))
                .filter(part -> !part.isEmpty())
                .map(part -> part.split("-"))
                .map(ends -> new Segment(Integer.parseInt(ends[0]), Integer.parseInt(ends[1])))
                .toList();
        return new LessonWatch(lessonId, new WatchedSegments(parsed), durationSeconds, positionSeconds);
    }
}
