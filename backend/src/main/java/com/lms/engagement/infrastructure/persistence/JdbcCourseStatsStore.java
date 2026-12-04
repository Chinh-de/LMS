package com.lms.engagement.infrastructure.persistence;

import com.lms.engagement.application.port.CourseStatsStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
class JdbcCourseStatsStore implements CourseStatsStore {

    private final JdbcTemplate jdbc;

    JdbcCourseStatsStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void addStudent(UUID courseId) {
        increment(courseId, 1, 0);
    }

    @Override
    public void addCompletedLesson(UUID courseId) {
        increment(courseId, 0, 1);
    }

    @Override
    public CourseStats find(UUID courseId) {
        return jdbc.query("""
                        select student_count, completed_lesson_count
                        from engagement.course_stats where course_id = ?""",
                        (row, n) -> new CourseStats(row.getInt(1), row.getInt(2)), courseId)
                .stream().findFirst().orElse(new CourseStats(0, 0));
    }

    private void increment(UUID courseId, int students, int lessons) {
        jdbc.update("""
                insert into engagement.course_stats as s (course_id, student_count, completed_lesson_count)
                values (?, ?, ?)
                on conflict (course_id) do update set
                    student_count = s.student_count + excluded.student_count,
                    completed_lesson_count = s.completed_lesson_count + excluded.completed_lesson_count""",
                courseId, students, lessons);
    }
}
