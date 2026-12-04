package com.lms.application.query.course;

import com.lms.application.api.course.CourseRole;
import com.lms.domain.course.MemberRole;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class ListCourseRolesQuery implements ListCourseRoles {

    @Override
    public List<Role> execute() {
        return Arrays.stream(MemberRole.values())
                .map(r -> new Role(CourseRole.valueOf(r.name()),
                        r.permissions().stream().map(Enum::name).collect(Collectors.toUnmodifiableSet())))
                .toList();
    }
}
