package com.lms.application.usecase.learning;

import com.lms.application.api.assessment.QuizResults;
import com.lms.application.api.course.CourseAssetUsageQuery;
import com.lms.application.api.course.CourseOutline;
import com.lms.application.api.course.CourseOutlineQuery;
import com.lms.application.api.course.LessonContentQuery;
import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.IdempotentConsumer;
import com.lms.application.shared.UnitOfWork;
import com.lms.domain.learning.enrollment.Enrollment;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Khi khóa hoặc luật chấm đổi, tính lại cho người chưa học xong: bài kiểm tra đã đạt từ trước
 * được hoàn thành (ví dụ bài mới dùng lại bài kiểm tra cũ, hay điểm đạt vừa hạ), rồi xét học xong khóa.
 * Không gỡ bài đã hoàn thành khi điểm đạt được nâng lên.
 */
public class RefreshCompletionsUseCase implements RefreshCompletions {

    private final EnrollmentRepository enrollments;
    private final CourseOutlineQuery outlines;
    private final LessonContentQuery contents;
    private final QuizResults quizResults;
    private final CourseAssetUsageQuery usage;
    private final IdempotentConsumer consumer;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public RefreshCompletionsUseCase(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                                     LessonContentQuery contents, QuizResults quizResults,
                                     CourseAssetUsageQuery usage,
                                     IdempotentConsumer consumer, UnitOfWork unitOfWork,
                                     EventPublisher publisher, Clock clock) {
        this.enrollments = enrollments;
        this.outlines = outlines;
        this.contents = contents;
        this.quizResults = quizResults;
        this.usage = usage;
        this.consumer = consumer;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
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

    @Override
    public void execute(QuizCommand command) {
        unitOfWork.execute(() -> {
            // Mã bài kiểm tra nằm trong nội dung bài học, nên tra được như mã file
            consumer.runOnce(command.eventId(), "learning.refresh-quiz-courses",
                    () -> usage.publishedLessonsUsing(command.quizId()).stream()
                            .map(CourseAssetUsageQuery.LessonUsage::courseId)
                            .distinct()
                            .forEach(this::refresh));
            return null;
        });
    }

    private void refresh(UUID courseId) {
        outlines.findPublished(courseId).ifPresent(outline -> {
            var lessonIds = CoursePath.lessonIds(outline);
            var passedLessons = passedQuizLessonsByStudent(outline);
            for (var enrollment : enrollments.findUnfinished(courseId)) {
                var passed = passedLessons.getOrDefault(enrollment.studentId(), List.of());
                if (catchUp(enrollment, passed, lessonIds)) {
                    enrollments.save(enrollment);
                    ProgressEvents.publish(enrollment, publisher);
                }
            }
        });
    }

    /** Trả về true nếu lượt học có thay đổi cần lưu. */
    private boolean catchUp(Enrollment enrollment, List<UUID> passedLessons, Set<UUID> lessonIds) {
        boolean changed = false;
        for (var lessonId : passedLessons) {
            if (!enrollment.hasCompleted(lessonId)) {
                enrollment.completeLesson(lessonId, lessonIds, clock);
                changed = true;
            }
        }
        return enrollment.refreshCompletion(lessonIds, clock) || changed;
    }

    /** Hỏi kết quả một lần cho mỗi bài kiểm tra, không hỏi theo từng học viên. */
    private Map<UUID, List<UUID>> passedQuizLessonsByStudent(CourseOutline outline) {
        var result = new HashMap<UUID, List<UUID>>();
        QuizLessons.byQuiz(outline, contents).forEach((quizId, lessons) ->
                quizResults.passedStudents(outline.courseId(), quizId).forEach(studentId ->
                        result.computeIfAbsent(studentId, id -> new ArrayList<>()).addAll(lessons)));
        return result;
    }
}
