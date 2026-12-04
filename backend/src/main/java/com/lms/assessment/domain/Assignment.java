package com.lms.assessment.domain;

import com.lms.shared.kernel.DomainException;

import java.time.Instant;
import java.util.UUID;

/** Bài tập tự luận của một khóa. */
public record Assignment(UUID id, UUID courseId, String title, String instructions, int maxScore,
                         Instant dueAt) {

    public Assignment {
        title = title == null ? "" : title.strip();
        instructions = instructions == null ? "" : instructions.strip();
        if (title.isEmpty() || title.length() > 200 || instructions.length() > 10_000
                || maxScore < 1 || maxScore > 1000 || dueAt == null) {
            throw new DomainException("invalid_assignment",
                    "Bài tập cần tên, hạn nộp và thang điểm từ 1 đến 1000");
        }
    }
}
