package com.lms.application.query.learning;

import com.lms.application.api.course.CourseOutline;
import com.lms.application.api.course.CourseOutlineQuery;
import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.course.CourseSummaryQuery.CourseSummary;
import com.lms.application.api.course.LessonContentQuery;
import com.lms.application.api.course.LessonContentQuery.LessonDetail;
import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.application.usecase.learning.CoursePath;
import com.lms.domain.learning.enrollment.Enrollment;
import com.lms.domain.learning.enrollment.LessonWatch;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class LearningPageQuery implements ViewLearning {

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

    @Override
    public Page page(UUID studentId, UUID courseId) {
        var enrollment = enrollment(studentId, courseId);
        var outline = outline(courseId);
        var path = CoursePath.steps(outline);
        var now = clock.instant();
        var lessons = outline.lessons().stream().map(l -> {
            var watch = enrollment.watch(l.lessonId());
            return new LessonStatus(l.lessonId(), l.position(), l.title(), l.sectionId(), l.sectionTitle(),
                    l.type(), l.availableFrom(), enrollment.hasCompleted(l.lessonId()),
                    enrollment.lockOf(l.lessonId(), path, now)
                            .map(reason -> LockReason.valueOf(reason.name())).orElse(null),
                    watch.map(LessonWatch::watchedPercent).orElse(0),
                    watch.map(LessonWatch::positionSeconds).orElse(0));
        }).toList();
        var title = courses.summaries(List.of(courseId)).stream()
                .map(CourseSummary::title).collect(Collectors.joining());
        return new Page(enrollment.id(), courseId, title,
                enrollment.progressPercent(CoursePath.lessonIds(outline)),
                enrollment.completedAt().isPresent(), lessons);
    }

    @Override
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
