package com.lms.learning.application.usecase;

import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.learning.domain.enrollment.WatchedSegments;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.DomainException;

import java.time.Clock;

public class RecordWatchUseCase implements RecordWatch {

    private final EnrollmentRepository enrollments;
    private final CourseOutlineQuery outlines;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public RecordWatchUseCase(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                              UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        this.enrollments = enrollments;
        this.outlines = outlines;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public Result execute(Command command) {
        // Đoạn sai bị từ chối trước khi mở transaction
        var segments = command.segments().stream()
                .map(s -> new WatchedSegments.Segment(s.from(), s.to()))
                .toList();
        return unitOfWork.execute(() -> {
            var open = OpenLesson.load(enrollments, outlines, command.studentId(),
                    command.enrollmentId(), command.lessonId(), clock.instant());
            if (!"VIDEO".equals(open.lesson().type())) {
                throw new DomainException("not_a_video", "Bài học này không phải video");
            }
            var enrollment = open.enrollment();
            var lessonIds = CoursePath.lessonIds(open.outline());
            enrollment.recordWatch(command.lessonId(), command.durationSeconds(),
                    command.positionSeconds(), segments, lessonIds, clock);
            enrollments.save(enrollment);
            ProgressEvents.publish(enrollment, publisher);

            var watch = enrollment.watch(command.lessonId()).orElseThrow();
            return new Result(watch.watchedPercent(), watch.positionSeconds(),
                    enrollment.hasCompleted(command.lessonId()), enrollment.progressPercent(lessonIds));
        });
    }
}
