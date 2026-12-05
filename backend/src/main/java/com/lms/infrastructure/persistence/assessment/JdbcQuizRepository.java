package com.lms.infrastructure.persistence.assessment;

import com.lms.application.port.assessment.QuizRepository;
import com.lms.domain.assessment.Quiz;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.sql.ResultSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcQuizRepository implements QuizRepository {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final RowMapper<Quiz> ROW =
            (row, index) -> JSON.readValue(row.getString("definition"), Quiz.class);

    private final JdbcTemplate jdbc;

    JdbcQuizRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Quiz> findById(UUID id) {
        return jdbc.query("select definition from quizzes where id = ?", ROW, id)
                .stream().findFirst();
    }

    @Override
    public List<Quiz> findByCourse(UUID courseId) {
        return jdbc.query("select definition from quizzes where course_id = ? order by created_at, id",
                ROW, courseId);
    }

    @Override
    public void save(Quiz quiz) {
        jdbc.update("""
                insert into quizzes (id, course_id, definition) values (?, ?, ?)
                on conflict (id) do update set definition = excluded.definition""",
                quiz.id(), quiz.courseId(), JSON.writeValueAsString(quiz));
    }

    @Override
    public int extraAttempts(UUID quizId, UUID studentId) {
        return jdbc.query("select extra from quiz_extra_attempts where quiz_id = ? and student_id = ?",
                (row, index) -> row.getInt("extra"), quizId, studentId).stream().findFirst().orElse(0);
    }

    @Override
    public boolean addExtraAttempts(UUID quizId, UUID studentId, int extra, int max) {
        // Dòng đang có bị khóa trong lúc cộng, nên hai lần cấp cùng lúc chạy lần lượt
        return jdbc.update("""
                insert into quiz_extra_attempts (quiz_id, student_id, extra) values (?, ?, ?)
                on conflict (quiz_id, student_id) do update set extra = quiz_extra_attempts.extra + excluded.extra
                where quiz_extra_attempts.extra + excluded.extra <= ?""",
                quizId, studentId, extra, max) == 1;
    }

    @Override
    public Map<UUID, Integer> extraAttemptsOf(UUID quizId) {
        var result = new HashMap<UUID, Integer>();
        jdbc.query("select student_id, extra from quiz_extra_attempts where quiz_id = ?",
                (ResultSet row) -> {
                    result.put(row.getObject("student_id", UUID.class), row.getInt("extra"));
                }, quizId);
        return result;
    }

    @Override
    public void delete(UUID quizId) {
        jdbc.update("delete from quiz_extra_attempts where quiz_id = ?", quizId);
        jdbc.update("delete from quizzes where id = ?", quizId);
    }
}
