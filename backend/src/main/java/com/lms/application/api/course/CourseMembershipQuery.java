package com.lms.application.api.course;

import java.util.Optional;
import java.util.UUID;

public interface CourseMembershipQuery {

    Optional<CourseRole> roleOf(UUID userId, UUID courseId);
}
