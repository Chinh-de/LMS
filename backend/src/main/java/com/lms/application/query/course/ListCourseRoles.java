package com.lms.application.query.course;

import com.lms.application.api.course.CourseRole;
import java.util.List;
import java.util.Set;

/** Các vai trò trong khóa và quyền của từng vai trò. */
public interface ListCourseRoles {

    record Role(CourseRole role, Set<String> permissions) {}

    List<Role> execute();
}
