package com.lms.learning.infrastructure.persistence;

import com.lms.learning.contracts.EnrollmentStatistics;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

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
}
