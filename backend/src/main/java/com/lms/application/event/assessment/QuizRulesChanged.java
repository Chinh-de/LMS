package com.lms.application.event.assessment;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/** Giảng viên sửa bài kiểm tra; điểm đạt hay cách tính điểm có thể đã đổi. */
public record QuizRulesChanged(UUID eventId, Instant occurredAt, UUID courseId, UUID quizId)
        implements IntegrationEvent {
}
