package com.lms.course.application.query;

import com.lms.course.application.port.CourseCatalog;
import com.lms.course.contracts.CourseRole;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import java.util.UUID;

public class ListManagedCoursesQuery implements ListManagedCourses {

    private final CourseCatalog catalog;

    public ListManagedCoursesQuery(CourseCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public PageResult<ManagedCourse> execute(UUID userId, PageQuery page) {
        var found = catalog.managedBy(userId, page);
        return new PageResult<>(found.items().stream()
                .map(c -> new ManagedCourse(c.id(), c.title(), c.status().name(),
                        CourseRole.valueOf(c.myRole().name())))
                .toList(), found.page(), found.size(), found.total());
    }
}
