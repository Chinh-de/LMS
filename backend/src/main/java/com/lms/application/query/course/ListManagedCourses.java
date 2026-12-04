package com.lms.application.query.course;

import com.lms.application.api.course.CourseRole;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import java.util.UUID;

/** Các khóa mà người dùng đang phụ trách. */
public interface ListManagedCourses {

    record ManagedCourse(UUID id, String title, String status, CourseRole myRole) {}

    PageResult<ManagedCourse> execute(UUID userId, PageQuery page);
}
