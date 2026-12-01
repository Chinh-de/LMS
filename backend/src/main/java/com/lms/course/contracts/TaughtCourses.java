package com.lms.course.contracts;

import java.util.List;
import java.util.UUID;

public interface TaughtCourses {

    /** Khóa mà người này là giảng viên. */
    List<UUID> taughtBy(UUID userId);
}
