package com.lms.engagement.application.usecase;

import com.lms.engagement.application.port.CourseStatsStore;
import com.lms.shared.application.IdempotentConsumer;
import com.lms.shared.application.UnitOfWork;

import java.util.UUID;

public class ProjectLessonCompletionUseCase implements ProjectLessonCompletion {

    private final CourseStatsStore stats;
    private final IdempotentConsumer consumer;
    private final UnitOfWork unitOfWork;

    public ProjectLessonCompletionUseCase(CourseStatsStore stats, IdempotentConsumer consumer,
                                          UnitOfWork unitOfWork) {
        this.stats = stats;
        this.consumer = consumer;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void execute(UUID eventId, UUID courseId) {
        unitOfWork.execute(() -> {
            consumer.runOnce(eventId, "engagement.completion-stats",
                    () -> stats.addCompletedLesson(courseId));
            return null;
        });
    }
}
