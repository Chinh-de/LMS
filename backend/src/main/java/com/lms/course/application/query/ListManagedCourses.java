package com.lms.course.application.query;

import com.lms.course.contracts.CourseRole;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import java.util.UUID;

/** Các khóa mà người dùng đang phụ trách. */
public interface ListManagedCourses {

    record ManagedCourse(UUID id, String title, String status, CourseRole myRole) {}

    PageResult<ManagedCourse> execute(UUID userId, PageQuery page);
}
