package com.lms.application.event.assessment;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/**
 * {@code scorePercent} là điểm lượt vừa chấm; {@code gradePercent} là điểm bài kiểm tra theo
 * cách tính giảng viên chọn; {@code passed} xét theo {@code gradePercent}.
 */
public record QuizGraded(UUID eventId, Instant occurredAt, UUID studentId, UUID courseId, UUID quizId,
                         int scorePercent, int gradePercent, boolean passed) implements IntegrationEvent {
}
