package com.lms.application.usecase.learning;

import com.lms.application.api.course.CourseOutlineQuery;
import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.IdempotentConsumer;
import com.lms.application.shared.UnitOfWork;

import java.time.Clock;
import java.util.UUID;

/** Khi khóa đổi (ví dụ xóa bài), người đã học hết các bài còn lại được tính là học xong. */
public class RefreshCompletionsUseCase implements RefreshCompletions {

    private final EnrollmentRepository enrollments;
    private final CourseOutlineQuery outlines;
    private final IdempotentConsumer consumer;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public RefreshCompletionsUseCase(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                                     IdempotentConsumer consumer, UnitOfWork unitOfWork,
                                     EventPublisher publisher, Clock clock) {
        this.publisher = publisher;
        this.enrollments = enrollments;
        this.outlines = outlines;
        this.consumer = consumer;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public void execute(Command command) {
        unitOfWork.execute(() -> {
            consumer.runOnce(command.eventId(), "learning.refresh-completions",
                    () -> refresh(command.courseId()));
            return null;
        });
    }

    private void refresh(UUID courseId) {
        outlines.findPublished(courseId).ifPresent(outline -> {
            var lessonIds = CoursePath.lessonIds(outline);
            for (var enrollment : enrollments.findUnfinished(courseId)) {
                if (enrollment.refreshCompletion(lessonIds, clock)) {
                    enrollments.save(enrollment);
                    ProgressEvents.publish(enrollment, publisher);
                }
            }
        });
    }
}
