package com.lms.learning.application.usecase;

import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.course.contracts.LessonContentQuery;
import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.IdempotentConsumer;
import com.lms.shared.application.UnitOfWork;

import java.time.Clock;
import java.util.UUID;

/** Đạt bài kiểm tra thì các bài học dùng nó được tính là hoàn thành. */
public class CompleteQuizLessonsUseCase implements CompleteQuizLessons {

    private final EnrollmentRepository enrollments;
    private final CourseOutlineQuery outlines;
    private final LessonContentQuery contents;
    private final IdempotentConsumer consumer;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public CompleteQuizLessonsUseCase(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                                      LessonContentQuery contents, IdempotentConsumer consumer,
                                      UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        this.enrollments = enrollments;
        this.outlines = outlines;
        this.contents = contents;
        this.consumer = consumer;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public void execute(Command command) {
        unitOfWork.execute(() -> {
            consumer.runOnce(command.eventId(), "learning.complete-quiz-lessons",
                    () -> complete(command.studentId(), command.courseId(), command.quizId()));
            return null;
        });
    }

    private void complete(UUID studentId, UUID courseId, UUID quizId) {
        var enrollment = enrollments.findByStudentAndCourse(studentId, courseId);
        var outline = outlines.findPublished(courseId);
        if (enrollment.isEmpty() || outline.isEmpty()) {
            return;
        }
        var lessonIds = CoursePath.lessonIds(outline.get());
        QuizLessons.using(outline.get(), contents, quizId)
                .forEach(lessonId -> enrollment.get().completeLesson(lessonId, lessonIds, clock));
        enrollments.save(enrollment.get());
        ProgressEvents.publish(enrollment.get(), publisher);
    }
}
