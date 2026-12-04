package com.lms.infrastructure.persistence.engagement;

import com.lms.application.port.engagement.TeachingStatistics;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Nối thành viên khóa với khóa và lượt học, thay cho việc hỏi từng khóa một. */
@Repository
class JdbcTeachingStatistics implements TeachingStatistics {

    private static final String TAUGHT = "select course_id from course_members where user_id = ? and role = 'INSTRUCTOR'";

    private final JdbcTemplate jdbc;

    JdbcTeachingStatistics(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<TaughtCourse> courses(UUID instructorId) {
        return jdbc.query("""
                        select c.id, c.title, c.status = 'PUBLISHED' as published, count(e.id) as students
                        from courses c
                        left join enrollments e on e.course_id = c.id and e.withdrawn_at is null
                        where c.id in (%s)
                        group by c.id, c.title, c.status""".formatted(TAUGHT),
                (row, index) -> new TaughtCourse(row.getObject("id", UUID.class), row.getString("title"),
                        row.getBoolean("published"), row.getInt("students")),
                instructorId);
    }

    @Override
    public int distinctStudents(UUID instructorId) {
        return jdbc.queryForObject("""
                select count(distinct student_id) from enrollments
                where withdrawn_at is null and course_id in (%s)""".formatted(TAUGHT), Integer.class, instructorId);
    }

    @Override
    public List<Instant> enrollmentDatesSince(UUID instructorId, Instant since) {
        return jdbc.query("""
                        select enrolled_at from enrollments
                        where withdrawn_at is null and enrolled_at >= ? and course_id in (%s)""".formatted(TAUGHT),
                (row, index) -> row.getTimestamp(1).toInstant(), Timestamp.from(since), instructorId);
    }
}
