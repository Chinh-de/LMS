package com.lms.infrastructure.persistence.course;

import com.lms.application.api.course.CourseStatistics;
import com.lms.application.api.course.TaughtCourses;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
class JdbcCourseNumbers implements CourseStatistics, TaughtCourses {

    private final JdbcTemplate jdbc;

    JdbcCourseNumbers(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Counts count() {
        return jdbc.queryForObject("""
                select count(*) filter (where status = 'PUBLISHED') as published,
                       count(*) filter (where status <> 'PUBLISHED') as draft
                from course.courses""",
                (row, n) -> new Counts(row.getLong("published"), row.getLong("draft")));
    }

    @Override
    public List<UUID> taughtBy(UUID userId) {
        return jdbc.queryForList(
                "select course_id from course.course_members where user_id = ? and role = 'INSTRUCTOR'",
                UUID.class, userId);
    }

    @Override
    public List<UUID> staffedBy(UUID userId) {
        return jdbc.queryForList("select course_id from course.course_members where user_id = ?", UUID.class, userId);
    }
}
