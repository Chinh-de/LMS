package com.lms.learning.application.usecase;

import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.learning.application.port.out.EnrollmentRepository;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.DomainException;

import java.time.Clock;

/**
 * Use case mẫu cho cả dự án: trong một transaction, tải aggregate, kiểm tra quyền,
 * gọi domain, lưu, rồi công bố integration event.
 */
public class CompleteLessonUseCase implements CompleteLesson {

    private final EnrollmentRepository enrollments;
    private final CourseOutlineQuery outlines;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public CompleteLessonUseCase(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                                 UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        this.enrollments = enrollments;
        this.outlines = outlines;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public Result execute(Command command) {
        return unitOfWork.execute(() -> {
            var open = OpenLesson.load(enrollments, outlines, command.studentId(),
                    command.enrollmentId(), command.lessonId(), clock.instant());
            var enrollment = open.enrollment();
            // Bài video chỉ hoàn thành qua việc xem đủ (RecordWatch)
            if ("VIDEO".equals(open.lesson().type()) && !enrollment.hasCompleted(command.lessonId())) {
                throw new DomainException("video_not_watched", "Hãy xem đủ video để hoàn thành bài này");
            }
            // Bài kiểm tra chỉ hoàn thành khi được chấm đạt (CompleteQuizLessons)
            if ("QUIZ".equals(open.lesson().type()) && !enrollment.hasCompleted(command.lessonId())) {
                throw new DomainException("quiz_not_passed", "Hãy làm bài kiểm tra đạt để hoàn thành bài này");
            }
            var lessonIds = CoursePath.lessonIds(open.outline());
            boolean wasCompleted = enrollment.hasCompleted(command.lessonId());
            enrollment.completeLesson(command.lessonId(), lessonIds, clock);
            if (!wasCompleted) {
                enrollments.save(enrollment);
                ProgressEvents.publish(enrollment, publisher);
            }
            return new Result(enrollment.progressPercent(lessonIds));
        });
    }
}
