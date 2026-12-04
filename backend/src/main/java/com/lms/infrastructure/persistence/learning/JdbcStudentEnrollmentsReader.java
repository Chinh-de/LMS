package com.lms.infrastructure.persistence.learning;

import com.lms.application.port.learning.StudentEnrollmentsReader;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/** Nối lượt học với khóa và bài của course để tính tiến độ cả trang trong một câu. */
@Repository
class JdbcStudentEnrollmentsReader implements StudentEnrollmentsReader {

    private static final RowMapper<Row> ROW = (row, index) -> new Row(
            row.getObject("id", UUID.class), row.getObject("course_id", UUID.class), row.getString("title"),
            row.getBoolean("published"), row.getBoolean("completed"), row.getLong("course_lessons"),
            row.getLong("done_lessons"), row.getTimestamp("last_activity_at").toInstant());

    // Bài còn hiệu lực: chưa xóa và nằm trong chương chưa xóa, giống Course.activeLessons()
    private static final String PAGE = """
            select e.id, e.course_id, coalesce(c.title, '') as title,
                   coalesce(c.status = 'PUBLISHED', false) as published,
                   e.completed_at is not null as completed, e.last_activity_at,
                   coalesce(p.course_lessons, 0) as course_lessons, coalesce(p.done_lessons, 0) as done_lessons
            from enrollments e
            left join courses c on c.id = e.course_id
            left join lateral (
                select count(*) as course_lessons, count(cl.lesson_id) as done_lessons
                from lessons l
                join sections s on s.course_id = l.course_id and s.section_id = l.section_id and not s.deleted
                left join completed_lessons cl on cl.enrollment_id = e.id and cl.lesson_id = l.lesson_id
                where l.course_id = e.course_id and not l.deleted and c.status = 'PUBLISHED'
            ) p on true
            where e.student_id = ? and e.withdrawn_at is null
            order by e.last_activity_at desc, e.id
            limit ? offset ?""";

    private final JdbcTemplate jdbc;

    JdbcStudentEnrollmentsReader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResult<Row> findByStudent(UUID studentId, PageQuery page) {
        long total = jdbc.queryForObject(
                "select count(*) from enrollments where student_id = ? and withdrawn_at is null",
                Long.class, studentId);
        var items = jdbc.query(PAGE, ROW, studentId, page.size(), (long) page.page() * page.size());
        return new PageResult<>(items, page.page(), page.size(), total);
    }
}
