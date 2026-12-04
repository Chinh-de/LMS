package com.lms.domain.course;

import java.util.EnumSet;
import java.util.Set;

public enum MemberRole {
    INSTRUCTOR(EnumSet.allOf(CoursePermission.class)),
    ASSISTANT(EnumSet.of(CoursePermission.SUBMISSION_GRADE, CoursePermission.DISCUSSION_MODERATE));

    private final Set<CoursePermission> permissions;

    MemberRole(Set<CoursePermission> permissions) {
        this.permissions = Set.copyOf(permissions);
    }

    public Set<CoursePermission> permissions() {
        return permissions;
    }
}
