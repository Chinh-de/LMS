package com.lms.learning.application.query;

import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.course.contracts.CourseSummaryQuery;
import com.lms.course.contracts.CourseSummaryQuery.CourseSummary;
import com.lms.learning.application.port.out.EnrollmentRepository;
import com.lms.learning.application.usecase.CoursePath;
import com.lms.learning.domain.enrollment.Enrollment;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public class MyEnrollmentsQuery {

    /** {@code published} bằng false: giảng viên đang ẩn khóa. */
    public record Item(UUID enrollmentId, UUID courseId, String title, boolean published,
                       int progressPercent, boolean completed, Instant lastActivityAt) {}

    private final EnrollmentRepository enrollments;
    private final CourseSummaryQuery courses;
    private final CourseOutlineQuery outlines;

    public MyEnrollmentsQuery(EnrollmentRepository enrollments, CourseSummaryQuery courses,
                              CourseOutlineQuery outlines) {
        this.enrollments = enrollments;
        this.courses = courses;
        this.outlines = outlines;
    }

    public PageResult<Item> execute(UUID studentId, PageQuery page) {
        var found = enrollments.findByStudent(studentId, page);
        var summaries = courses.summaries(found.items().stream().map(Enrollment::courseId).toList())
                .stream().collect(Collectors.toMap(CourseSummary::courseId, Function.identity()));
        var items = found.items().stream().map(enrollment -> {
            var summary = summaries.get(enrollment.courseId());
            var lessonIds = outlines.findPublished(enrollment.courseId())
                    .map(CoursePath::lessonIds).orElse(Set.of());
            return new Item(enrollment.id(), enrollment.courseId(), summary == null ? "" : summary.title(),
                    summary != null && summary.published(), enrollment.progressPercent(lessonIds),
                    enrollment.completedAt().isPresent(), enrollment.lastActivityAt());
        }).toList();
        return new PageResult<>(items, found.page(), found.size(), found.total());
    }
}
