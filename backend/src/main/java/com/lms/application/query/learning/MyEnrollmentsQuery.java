package com.lms.application.query.learning;

import com.lms.application.port.learning.StudentEnrollmentsReader;
import com.lms.domain.learning.enrollment.Enrollment;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.UUID;

public class MyEnrollmentsQuery implements ListMyEnrollments {

    private final StudentEnrollmentsReader enrollments;

    public MyEnrollmentsQuery(StudentEnrollmentsReader enrollments) {
        this.enrollments = enrollments;
    }

    @Override
    public PageResult<Item> execute(UUID studentId, PageQuery page) {
        var found = enrollments.findByStudent(studentId, page);
        var items = found.items().stream()
                .map(row -> new Item(row.enrollmentId(), row.courseId(), row.title(), row.published(),
                        Enrollment.progressPercent(row.completed(), row.doneLessons(), row.courseLessons()),
                        row.completed(), row.lastActivityAt()))
                .toList();
        return new PageResult<>(items, found.page(), found.size(), found.total());
    }
}
