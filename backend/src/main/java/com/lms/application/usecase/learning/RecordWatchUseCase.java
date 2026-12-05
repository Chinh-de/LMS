package com.lms.application.usecase.learning;

import com.lms.application.api.course.CourseOutlineQuery;
import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.domain.learning.enrollment.WatchedSegments;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.domain.learning.completion.LessonCompletionRules;
import com.lms.kernel.DomainException;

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
            if (!LessonCompletionRules.of(open.lesson().type()).tracksWatching()) {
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
