package com.lms.learning.application.query;

import com.lms.course.contracts.CourseOutline;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.course.contracts.CourseSummaryQuery;
import com.lms.course.contracts.CourseSummaryQuery.CourseSummary;
import com.lms.course.contracts.LessonContentQuery;
import com.lms.course.contracts.LessonContentQuery.LessonDetail;
import com.lms.learning.application.port.out.EnrollmentRepository;
import com.lms.learning.application.usecase.CoursePath;
import com.lms.learning.domain.enrollment.Enrollment;
import com.lms.learning.domain.enrollment.LessonWatch;
import com.lms.learning.domain.enrollment.LockReason;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Trang học: lộ trình kèm trạng thái, và nội dung của một bài đang mở. */
public class LearningPageQuery {

    /** {@code lockReason} null: học được. {@code positionSeconds}: vị trí xem tiếp. */
    public record LessonStatus(UUID lessonId, int position, String title, UUID sectionId,
                               String sectionTitle, String type, Instant availableFrom, boolean completed,
                               LockReason lockReason, int watchedPercent, int positionSeconds) {}

    public record Page(UUID enrollmentId, UUID courseId, String title, int progressPercent,
                       boolean completed, List<LessonStatus> lessons) {}

    private final EnrollmentRepository enrollments;
    private final CourseOutlineQuery outlines;
    private final CourseSummaryQuery courses;
    private final LessonContentQuery contents;
    private final Clock clock;

    public LearningPageQuery(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                             CourseSummaryQuery courses, LessonContentQuery contents, Clock clock) {
        this.enrollments = enrollments;
        this.outlines = outlines;
        this.courses = courses;
        this.contents = contents;
        this.clock = clock;
    }

    public Page page(UUID studentId, UUID courseId) {
        var enrollment = enrollment(studentId, courseId);
        var outline = outline(courseId);
        var path = CoursePath.steps(outline);
        var now = clock.instant();
        var lessons = outline.lessons().stream().map(l -> {
            var watch = enrollment.watch(l.lessonId());
            return new LessonStatus(l.lessonId(), l.position(), l.title(), l.sectionId(), l.sectionTitle(),
                    l.type(), l.availableFrom(), enrollment.hasCompleted(l.lessonId()),
                    enrollment.lockOf(l.lessonId(), path, now).orElse(null),
                    watch.map(LessonWatch::watchedPercent).orElse(0),
                    watch.map(LessonWatch::positionSeconds).orElse(0));
        }).toList();
        var title = courses.summaries(List.of(courseId)).stream()
                .map(CourseSummary::title).collect(Collectors.joining());
        return new Page(enrollment.id(), courseId, title,
                enrollment.progressPercent(CoursePath.lessonIds(outline)),
                enrollment.completedAt().isPresent(), lessons);
    }

    public LessonDetail lesson(UUID studentId, UUID courseId, UUID lessonId) {
        var enrollment = enrollment(studentId, courseId);
        CoursePath.requireOpen(enrollment, outline(courseId), lessonId, clock.instant());
        return contents.findPublishedLesson(courseId, lessonId)
                .orElseThrow(() -> new NotFoundException("lesson_not_found", "Không tìm thấy bài học"));
    }

    private Enrollment enrollment(UUID studentId, UUID courseId) {
        return enrollments.findByStudentAndCourse(studentId, courseId)
                .orElseThrow(() -> new ForbiddenException("not_enrolled", "Bạn chưa đăng ký khóa này"));
    }

    private CourseOutline outline(UUID courseId) {
        return outlines.findPublished(courseId)
                .orElseThrow(() -> new NotFoundException("course_not_found", "Khóa học không khả dụng"));
    }
}
