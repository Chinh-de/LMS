package com.lms.assessment.infrastructure.persistence;

import com.lms.assessment.application.port.AttemptRepository;
import com.lms.assessment.domain.Answer;
import com.lms.assessment.domain.Attempt;
import com.lms.assessment.domain.PaperQuestion;
import com.lms.shared.kernel.ConflictException;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcAttemptRepository implements AttemptRepository {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final RowMapper<Attempt> ROW = (row, index) -> Attempt.restore(
            row.getObject("id", UUID.class), row.getObject("quiz_id", UUID.class),
            row.getObject("course_id", UUID.class), row.getObject("student_id", UUID.class),
            row.getInt("number"),
            JSON.readValue(row.getString("paper"), new TypeReference<List<PaperQuestion>>() {
            }),
            instant(row, "started_at"), instant(row, "deadline"),
            JSON.readValue(row.getString("answers"), new TypeReference<Map<UUID, Answer>>() {
            }),
            row.getLong("revision"), instant(row, "submitted_at"),
            row.getObject("score_percent", Integer.class));

    private final JdbcTemplate jdbc;

    JdbcAttemptRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Attempt> findForUpdate(UUID id) {
        return jdbc.query("select * from assessment.attempts where id = ? for update", ROW, id)
                .stream().findFirst();
    }

    @Override
    public List<Attempt> findByStudent(UUID studentId, UUID quizId, UUID courseId) {
        return jdbc.query("""
                select * from assessment.attempts
                where student_id = ? and quiz_id = ? and course_id = ? order by number""",
                ROW, studentId, quizId, courseId);
    }

    @Override
    public List<Attempt> findSubmittedInCourse(UUID courseId) {
        return jdbc.query("""
                select * from assessment.attempts
                where course_id = ? and submitted_at is not null order by number""", ROW, courseId);
    }

    @Override
    public void add(Attempt a) {
        try {
            jdbc.update("""
                    insert into assessment.attempts (id, quiz_id, course_id, student_id, number, paper,
                        answers, revision, started_at, deadline)
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                    a.id(), a.quizId(), a.courseId(), a.studentId(), a.number(),
                    JSON.writeValueAsString(a.paper()), JSON.writeValueAsString(a.answers()), a.revision(),
                    Timestamp.from(a.startedAt()), Timestamp.from(a.deadline()));
        } catch (DuplicateKeyException concurrentStart) {
            throw new ConflictException("attempt_already_started", "Bạn vừa bắt đầu một lượt làm bài khác");
        }
    }

    @Override
    public void save(Attempt a) {
        jdbc.update("""
                update assessment.attempts
                set answers = ?, revision = ?, submitted_at = ?, score_percent = ? where id = ?""",
                JSON.writeValueAsString(a.answers()), a.revision(),
                a.submittedAt().map(Timestamp::from).orElse(null), a.scorePercent().orElse(null), a.id());
    }

    @Override
    public PageResult<Attempt> findSubmittedByStudent(UUID studentId, PageQuery page) {
        var items = jdbc.query("""
                select * from assessment.attempts
                where student_id = ? and submitted_at is not null
                order by submitted_at desc, id limit ? offset ?""",
                ROW, studentId, page.size(), (long) page.page() * page.size());
        long total = jdbc.queryForObject("""
                select count(*) from assessment.attempts
                where student_id = ? and submitted_at is not null""", Long.class, studentId);
        return new PageResult<>(items, page.page(), page.size(), total);
    }

    @Override
    public List<UUID> findOpenWithDeadlineBefore(Instant cutoff, int limit) {
        return jdbc.queryForList("""
                select id from assessment.attempts
                where submitted_at is null and deadline < ? order by deadline limit ?""",
                UUID.class, Timestamp.from(cutoff), limit);
    }

    private static Instant instant(ResultSet row, String column) throws SQLException {
        var value = row.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }
}
