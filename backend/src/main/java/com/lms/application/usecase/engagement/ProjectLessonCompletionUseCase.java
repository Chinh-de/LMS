package com.lms.application.usecase.engagement;

import com.lms.application.port.engagement.CourseStatsStore;
import com.lms.application.shared.IdempotentConsumer;
import com.lms.application.shared.UnitOfWork;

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
