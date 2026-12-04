package com.lms.assessment.application.usecase;

import com.lms.assessment.application.port.AssignmentRepository;
import com.lms.assessment.contracts.AssignmentDueSoon;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

/** Mỗi bài tập được nhắc một lần khi còn chưa tới một ngày; đổi hạn chung thì được nhắc lại. */
public class RemindDueAssignmentsUseCase implements RemindDueAssignments {

    private static final Duration WINDOW = Duration.ofHours(24);

    private final AssignmentRepository assignments;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public RemindDueAssignmentsUseCase(AssignmentRepository assignments, UnitOfWork unitOfWork,
                                       EventPublisher publisher, Clock clock) {
        this.assignments = assignments;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public void execute() {
        unitOfWork.execute(() -> {
            var now = clock.instant();
            for (var assignment : assignments.claimDueForReminder(now, now.plus(WINDOW))) {
                publisher.publish(List.of(new AssignmentDueSoon(UUID.randomUUID(), now, assignment.courseId(),
                        assignment.id(), assignment.title(), assignment.dueAt(),
                        assignments.settledStudents(assignment.id()))));
            }
            return null;
        });
    }
}
