package com.lms.course.application.query;

import com.lms.course.contracts.CourseRole;
import com.lms.course.domain.MemberRole;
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
