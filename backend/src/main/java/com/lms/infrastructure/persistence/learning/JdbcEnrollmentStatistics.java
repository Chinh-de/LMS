package com.lms.infrastructure.persistence.learning;

import com.lms.application.api.learning.EnrollmentStatistics;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
class JdbcEnrollmentStatistics implements EnrollmentStatistics {

    private final JdbcTemplate jdbc;

    JdbcEnrollmentStatistics(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long activeEnrollments() {
        return jdbc.queryForObject("select count(*) from learning.enrollments where withdrawn_at is null", Long.class);
    }

    @Override
    public Map<UUID, Integer> largestCourses(int limit) {
        var sizes = new LinkedHashMap<UUID, Integer>();
        jdbc.query("""
                        select course_id, count(*) as students from learning.enrollments
                        where withdrawn_at is null group by course_id order by students desc, course_id limit ?""",
                row -> {
                    sizes.put(row.getObject("course_id", UUID.class), row.getInt("students"));
                }, limit);
        return sizes;
    }

    @Override
    public List<Instant> activeEnrollmentDatesSince(Instant from) {
        return jdbc.query("select enrolled_at from learning.enrollments where withdrawn_at is null "
                        + "and enrolled_at >= ?",
                (row, index) -> row.getTimestamp(1).toInstant(), Timestamp.from(from));
    }
}
