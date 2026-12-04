package com.lms.application.api.learning;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface EnrollmentStatistics {

    /** Lượt đăng ký đang hiệu lực. */
    long activeEnrollments();

    /** Số người đang học theo khóa, chỉ gồm các khóa đông nhất, nhiều trước. */
    Map<UUID, Integer> largestCourses(int limit);

    /** Ngày đăng ký của các lượt còn hiệu lực từ thời điểm này. */
    List<Instant> activeEnrollmentDatesSince(Instant from);
}
