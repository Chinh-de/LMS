package com.lms.infrastructure.persistence.assessment;

import com.lms.application.port.assessment.QuestionRepository;
import com.lms.domain.assessment.Difficulty;
import com.lms.domain.assessment.Option;
import com.lms.domain.assessment.Question;
import com.lms.domain.assessment.QuestionType;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Câu hỏi là một bản ghi độc lập, lựa chọn luôn đọc ghi cả cụm nên lưu JSON; JDBC là đủ. */
@Repository
class JdbcQuestionRepository implements QuestionRepository {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final RowMapper<Question> ROW = (row, index) -> new Question(
            row.getObject("id", UUID.class), row.getObject("course_id", UUID.class), row.getString("topic"),
            Difficulty.valueOf(row.getString("difficulty")), QuestionType.valueOf(row.getString("type")),
            row.getString("text"),
            JSON.readValue(row.getString("options"), new TypeReference<List<Option>>() {
            }),
            JSON.readValue(row.getString("accepted_answers"), new TypeReference<List<String>>() {
            }));

    private final JdbcTemplate jdbc;

    JdbcQuestionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Question> findById(UUID id) {
        return jdbc.query("select * from questions where id = ?", ROW, id).stream().findFirst();
    }

    @Override
    public List<Question> findAll(UUID courseId) {
        return jdbc.query("select * from questions where course_id = ?", ROW, courseId);
    }

    @Override
    public void add(Question q) {
        jdbc.update("""
                insert into questions
                (id, course_id, topic, difficulty, type, text, options, accepted_answers)
                values (?, ?, ?, ?, ?, ?, ?, ?)""",
                q.id(), q.courseId(), q.topic(), q.difficulty().name(), q.type().name(), q.text(),
                JSON.writeValueAsString(q.options()), JSON.writeValueAsString(q.acceptedAnswers()));
    }

    @Override
    public void update(Question q) {
        jdbc.update("""
                update questions
                set topic = ?, difficulty = ?, type = ?, text = ?, options = ?, accepted_answers = ?
                where id = ?""",
                q.topic(), q.difficulty().name(), q.type().name(), q.text(),
                JSON.writeValueAsString(q.options()), JSON.writeValueAsString(q.acceptedAnswers()), q.id());
    }

    @Override
    public void delete(UUID id) {
        jdbc.update("delete from questions where id = ?", id);
    }

    @Override
    public PageResult<Question> find(UUID courseId, String topic, Difficulty difficulty, PageQuery page) {
        var where = new StringBuilder(" from questions where course_id = ?");
        var arguments = new ArrayList<Object>(List.of(courseId));
        if (topic != null) {
            where.append(" and topic = ?");
            arguments.add(topic);
        }
        if (difficulty != null) {
            where.append(" and difficulty = ?");
            arguments.add(difficulty.name());
        }
        long total = jdbc.queryForObject("select count(*)" + where, Long.class, arguments.toArray());
        arguments.add(page.size());
        arguments.add((long) page.page() * page.size());
        var items = jdbc.query("select *" + where + " order by created_at, id limit ? offset ?",
                ROW, arguments.toArray());
        return new PageResult<>(items, page.page(), page.size(), total);
    }

    @Override
    public List<TopicCount> countByTopic(UUID courseId) {
        return jdbc.query("""
                select topic, difficulty, count(*) as available from questions where course_id = ?
                group by topic, difficulty order by topic, difficulty""",
                (row, index) -> new TopicCount(row.getString("topic"), Difficulty.valueOf(row.getString("difficulty")),
                        row.getLong("available")), courseId);
    }
}
