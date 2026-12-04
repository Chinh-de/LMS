package com.lms.course.presentation.rest;

import com.lms.course.application.query.ListCourseRoles;
import com.lms.course.contracts.CourseRole;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/** Quyền theo từng khóa là cố định; trang phân quyền chỉ hiển thị. */
@RestController
class CourseRoleController {

    record Role(CourseRole role, Set<String> permissions) {}

    private final ListCourseRoles roles;

    CourseRoleController(ListCourseRoles roles) {
        this.roles = roles;
    }

    @GetMapping("/api/v1/course-roles")
    List<Role> list() {
        return roles.execute().stream().map(r -> new Role(r.role(), r.permissions())).toList();
    }
}
