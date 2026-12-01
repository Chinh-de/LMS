package com.lms.assessment.domain;

import java.time.Instant;
import java.util.UUID;

/** Một dòng lịch sử điểm. {@code score} null nghĩa là sau thay đổi này bài chưa có điểm. */
public record GradeEntry(Integer score, String comment, UUID graderId, Instant at, boolean undo) {
}
