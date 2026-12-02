package com.lms.course.presentation.rest;

import com.lms.course.domain.CoursePermission;
import com.lms.course.domain.MemberRole;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Quyền theo từng khóa là cố định; trang phân quyền chỉ hiển thị. */
@RestController
class CourseRoleController {

    record Role(MemberRole role, Set<CoursePermission> permissions) {}

    @GetMapping("/api/v1/course-roles")
    List<Role> list() {
        return Arrays.stream(MemberRole.values()).map(r -> new Role(r, r.permissions())).toList();
    }
}
