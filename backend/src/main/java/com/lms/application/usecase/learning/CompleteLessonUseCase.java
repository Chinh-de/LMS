package com.lms.application.usecase.learning;

import com.lms.application.api.course.CourseOutlineQuery;
import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.domain.learning.completion.LessonCompletionRules;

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
            boolean wasCompleted = enrollment.hasCompleted(command.lessonId());
            // Bài đã xong thì bấm lại vẫn trả kết quả, không hỏi lại luật của loại bài
            if (!wasCompleted) {
                LessonCompletionRules.of(open.lesson().type()).requireSelfCompletable();
            }
            var lessonIds = CoursePath.lessonIds(open.outline());
            enrollment.completeLesson(command.lessonId(), lessonIds, clock);
            if (!wasCompleted) {
                enrollments.save(enrollment);
                ProgressEvents.publish(enrollment, publisher);
            }
            return new Result(enrollment.progressPercent(lessonIds));
        });
    }
}
