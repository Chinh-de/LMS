package com.lms.application.query.learning;

import com.lms.application.api.course.CourseOutlineQuery;
import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.course.CourseSummaryQuery.CourseSummary;
import com.lms.application.port.learning.EnrollmentRepository;
import com.lms.application.usecase.learning.CoursePath;
import com.lms.domain.learning.enrollment.Enrollment;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public class MyEnrollmentsQuery implements ListMyEnrollments {

    private final EnrollmentRepository enrollments;
    private final CourseSummaryQuery courses;
    private final CourseOutlineQuery outlines;

    public MyEnrollmentsQuery(EnrollmentRepository enrollments, CourseSummaryQuery courses,
                              CourseOutlineQuery outlines) {
        this.enrollments = enrollments;
        this.courses = courses;
        this.outlines = outlines;
    }

    @Override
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
