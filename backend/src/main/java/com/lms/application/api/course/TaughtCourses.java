package com.lms.application.api.course;

import java.util.List;
import java.util.UUID;

public interface TaughtCourses {

    /** Khóa mà người này là giảng viên. */
    List<UUID> taughtBy(UUID userId);

    /** Khóa mà người này là giảng viên hoặc trợ giảng. */
    List<UUID> staffedBy(UUID userId);
}
