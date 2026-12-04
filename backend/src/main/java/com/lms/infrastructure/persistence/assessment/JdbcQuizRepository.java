package com.lms.infrastructure.persistence.assessment;

import com.lms.application.port.assessment.QuizRepository;
import com.lms.domain.assessment.Quiz;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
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
        return jdbc.query("select definition from assessment.quizzes where id = ?", ROW, id)
                .stream().findFirst();
    }

    @Override
    public List<Quiz> findByCourse(UUID courseId) {
        return jdbc.query("select definition from assessment.quizzes where course_id = ? order by created_at, id",
                ROW, courseId);
    }

    @Override
    public void save(Quiz quiz) {
        jdbc.update("""
                insert into assessment.quizzes (id, course_id, definition) values (?, ?, ?)
                on conflict (id) do update set definition = excluded.definition""",
                quiz.id(), quiz.courseId(), JSON.writeValueAsString(quiz));
    }
}
