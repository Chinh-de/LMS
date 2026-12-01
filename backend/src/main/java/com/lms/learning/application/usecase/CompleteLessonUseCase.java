package com.lms.learning.application.usecase;

import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.course.contracts.LessonRef;
import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.learning.contracts.LessonCompleted;
import com.lms.learning.domain.enrollment.Enrollment;
import com.lms.learning.domain.enrollment.LessonCompletedInEnrollment;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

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
            var enrollment = enrollments.findById(command.enrollmentId())
                    .orElseThrow(() -> new NotFoundException("enrollment_not_found", "Không tìm thấy lượt học"));
            if (!enrollment.belongsTo(command.studentId())) {
                throw new ForbiddenException("not_your_enrollment", "Đây không phải lượt học của bạn");
            }
            var lessons = outlines.findPublished(enrollment.courseId())
                    .orElseThrow(() -> new NotFoundException("course_not_found", "Khóa học không khả dụng"))
                    .lessons();
            if (lessons.stream().noneMatch(lesson -> lesson.lessonId().equals(command.lessonId()))) {
                throw new DomainException("lesson_not_in_course", "Bài học không thuộc khóa này");
            }

            var lessonIds = lessons.stream().map(LessonRef::lessonId).collect(Collectors.toSet());
            enrollment.completeLesson(command.lessonId(), lessonIds, clock);

            var events = toIntegrationEvents(enrollment);
            if (!events.isEmpty()) {
                enrollments.save(enrollment);
                publisher.publish(events);
            }
            return new Result(enrollment.progressPercent(lessonIds));
        });
    }

    private static List<LessonCompleted> toIntegrationEvents(Enrollment enrollment) {
        return enrollment.pullEvents().stream()
                .filter(LessonCompletedInEnrollment.class::isInstance)
                .map(LessonCompletedInEnrollment.class::cast)
                .map(event -> new LessonCompleted(UUID.randomUUID(), event.occurredAt(), enrollment.id(),
                        enrollment.studentId(), enrollment.courseId(), event.lessonId(),
                        event.progressPercent()))
                .toList();
    }
}
