package com.lms.application.query.course;

import com.lms.application.port.course.CourseCatalog;
import com.lms.application.api.course.CourseRole;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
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
